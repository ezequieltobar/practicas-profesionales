package cl.ipss.practicas.service;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.ipss.practicas.dto.PracticaForm;
import cl.ipss.practicas.exception.NoEncontradoException;
import cl.ipss.practicas.exception.ReglaNegocioException;
import cl.ipss.practicas.model.Empresa;
import cl.ipss.practicas.model.Estudiante;
import cl.ipss.practicas.model.JefeDirecto;
import cl.ipss.practicas.model.Persona;
import cl.ipss.practicas.model.Practica;
import cl.ipss.practicas.model.Profesor;
import cl.ipss.practicas.repository.EmpresaRepository;
import cl.ipss.practicas.repository.EstudianteRepository;
import cl.ipss.practicas.repository.JefeDirectoRepository;
import cl.ipss.practicas.repository.PersonaRepository;
import cl.ipss.practicas.repository.PracticaRepository;
import cl.ipss.practicas.repository.ProfesorRepository;
import cl.ipss.practicas.validacion.RutValidator;
import lombok.RequiredArgsConstructor;

/**
 * Lógica de negocio de las prácticas profesionales (capa Service).
 *
 * TRANSACCIONES:
 *  - La clase es @Transactional(readOnly = true): las consultas no bloquean ni escriben.
 *  - Los métodos que escriben (crear, actualizar, eliminar) declaran su propio @Transactional.
 *    Registrar una práctica guarda hasta TRES tablas (empresa, jefe directo y práctica); si cualquier
 *    paso falla, Spring hace rollback y no queda nada a medio guardar.
 *
 * PERMISOS: actualizar y eliminar tienen @PreAuthorize("hasRole('PROFESOR')"), además de la regla por URL.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PracticaService {

    private final PracticaRepository practicaRepository;
    private final EstudianteRepository estudianteRepository;
    private final ProfesorRepository profesorRepository;
    private final EmpresaRepository empresaRepository;
    private final JefeDirectoRepository jefeDirectoRepository;
    private final PersonaRepository personaRepository;

    // =====================================================================
    // LEER
    // =====================================================================

    /** Profesor: todas las prácticas, o solo las de un estudiante si se indica el filtro. */
    public List<Practica> listar(Long estudianteId) {
        return listar(estudianteId, null);
    }

    /**
     * Profesor: filtra por estudiante y/o texto libre (estudiante, empresa o jefe directo).
     * El texto se normaliza a minúsculas y se envuelve en comodines para el LIKE.
     */
    public List<Practica> listar(Long estudianteId, String texto) {
        String filtro = (texto == null || texto.isBlank())
                ? null
                : "%" + texto.trim().toLowerCase() + "%";
        return practicaRepository.buscar(estudianteId, filtro);
    }

    /** Estudiante: solo sus propias prácticas. */
    public List<Practica> listarDeEstudiante(Long estudianteId) {
        return practicaRepository.findByEstudianteIdOrderByFechaInicioDesc(estudianteId);
    }

    public Practica obtener(Long id) {
        return practicaRepository.buscarConDetalle(id)
                .orElseThrow(() -> new NoEncontradoException("La práctica " + id + " no existe"));
    }

    /**
     * Estudiante: una práctica solo si es suya. Si es de otro estudiante se responde "no encontrada"
     * (y no "prohibido"), para no revelar siquiera que ese registro existe.
     */
    public Practica obtenerDeEstudiante(Long id, Long estudianteId) {
        Practica practica = obtener(id);
        if (!practica.getEstudiante().getId().equals(estudianteId)) {
            throw new NoEncontradoException("La práctica " + id + " no existe");
        }
        return practica;
    }

    // =====================================================================
    // CREAR (estudiante y profesor)
    // =====================================================================

    @Transactional
    @PreAuthorize("hasRole('PROFESOR')")
    public Practica crear(PracticaForm form, Long estudianteId) {
        return crearPractica(form, estudianteId, true);
    }

    @Transactional
    @PreAuthorize("hasRole('ESTUDIANTE')")
    public Practica crearDeEstudiante(PracticaForm form, Long estudianteId) {
        return crearPractica(form, estudianteId, false);
    }

    private Practica crearPractica(PracticaForm form, Long estudianteId, boolean actualizarReferencias) {
        Practica practica = new Practica();
        aplicarFormulario(practica, form, estudianteId, actualizarReferencias);
        return practicaRepository.save(practica);
    }

    // =====================================================================
    // ACTUALIZAR y ELIMINAR (solo profesor)
    // =====================================================================

    @Transactional
    @PreAuthorize("hasRole('PROFESOR')")
    public Practica actualizar(Long id, PracticaForm form) {
        Practica practica = obtener(id);
        aplicarFormulario(practica, form, form.getEstudianteId(), true);
        return practicaRepository.save(practica);
    }

    @Transactional
    @PreAuthorize("hasRole('PROFESOR')")
    public void eliminar(Long id) {
        Practica practica = obtener(id);
        practicaRepository.delete(practica);
    }

    /** Llena el formulario con los datos actuales, para editar una práctica. */
    public PracticaForm formularioDe(Practica p) {
        PracticaForm f = new PracticaForm();
        f.setEstudianteId(p.getEstudiante().getId());
        f.setProfesorSupervisorId(p.getProfesorSupervisor().getId());
        f.setFechaInicio(p.getFechaInicio());
        f.setFechaTermino(p.getFechaTermino());
        f.setDescripcionActividades(p.getDescripcionActividades());
        f.setEmpresaRut(p.getEmpresa().getRut());
        f.setEmpresaNombre(p.getEmpresa().getNombre());
        f.setEmpresaDireccion(p.getEmpresa().getDireccion());
        f.setEmpresaTelefono(p.getEmpresa().getTelefono());
        f.setEmpresaRubro(p.getEmpresa().getRubro());
        f.setJefeNombre(p.getJefeDirecto().getNombre());
        f.setJefeApellido(p.getJefeDirecto().getApellido());
        f.setJefeRut(p.getJefeDirecto().getRut());
        f.setJefeCargo(p.getJefeDirecto().getCargo());
        f.setJefeEmail(p.getJefeDirecto().getEmail());
        f.setJefeTelefono(p.getJefeDirecto().getTelefono());
        return f;
    }

    // =====================================================================
    // Reglas de negocio
    // =====================================================================

    /**
     * Pasa los datos del formulario a la práctica, aplicando las reglas en este orden:
     *  1. El estudiante y el profesor supervisor deben existir.
     *  2. El estudiante no puede tener otra práctica con fechas superpuestas.
     *  3. La empresa y el jefe se buscan por RUT. El estudiante reutiliza sus datos guardados.
     * Si una regla falla se lanza ReglaNegocioException y la transacción se deshace completa.
     */
    private void aplicarFormulario(Practica practica, PracticaForm form, Long estudianteId,
            boolean actualizarReferencias) {
        // Serializa los registros de un mismo estudiante antes de consultar el cruce de fechas.
        Estudiante estudiante = estudianteId == null ? null : (practica.getId() == null
                ? estudianteRepository.buscarParaRegistro(estudianteId)
                : estudianteRepository.findById(estudianteId)).orElse(null);
        if (estudiante == null) {
            throw new ReglaNegocioException("estudianteId", "Debe seleccionar un estudiante válido");
        }
        Profesor profesor = profesorRepository.findById(form.getProfesorSupervisorId())
                .orElseThrow(() -> new ReglaNegocioException("profesorSupervisorId", "El profesor seleccionado no existe"));

        Long excluirId = practica.getId() == null ? -1L : practica.getId();
        if (practicaRepository.existeSuperpuesta(estudiante.getId(), excluirId, form.getFechaInicio(), form.getFechaTermino())) {
            throw new ReglaNegocioException("fechaInicio",
                    "El estudiante ya tiene otra práctica registrada en esas fechas");
        }

        Empresa empresa = registrarEmpresa(form, actualizarReferencias);
        JefeDirecto jefe = registrarJefeDirecto(form, empresa, actualizarReferencias);

        practica.setEstudiante(estudiante);
        practica.setProfesorSupervisor(profesor);
        practica.setEmpresa(empresa);
        practica.setJefeDirecto(jefe);
        practica.setFechaInicio(form.getFechaInicio());
        practica.setFechaTermino(form.getFechaTermino());
        practica.setDescripcionActividades(form.getDescripcionActividades().trim());
    }

    private Empresa registrarEmpresa(PracticaForm form, boolean actualizarReferencias) {
        String rut = RutValidator.normalizar(form.getEmpresaRut());
        Empresa empresa = empresaRepository.findByRut(rut).orElseGet(Empresa::new);
        if (empresa.getId() != null && !actualizarReferencias) {
            return empresa;
        }
        empresa.setRut(rut);
        empresa.setNombre(form.getEmpresaNombre().trim());
        empresa.setDireccion(form.getEmpresaDireccion().trim());
        empresa.setTelefono(form.getEmpresaTelefono().trim());
        empresa.setRubro(vacioANull(form.getEmpresaRubro()));
        return empresaRepository.save(empresa);
    }

    private JefeDirecto registrarJefeDirecto(PracticaForm form, Empresa empresa, boolean actualizarReferencias) {
        String rut = RutValidator.normalizar(form.getJefeRut());
        Persona existente = personaRepository.findByRut(rut).orElse(null);
        if (existente != null && !(existente instanceof JefeDirecto)) {
            throw new ReglaNegocioException("jefeRut", "Ese RUT ya pertenece a un estudiante o profesor del sistema");
        }
        JefeDirecto jefe = existente == null ? new JefeDirecto() : (JefeDirecto) existente;

        String email = form.getJefeEmail().trim().toLowerCase();
        Long idActual = jefe.getId() == null ? -1L : jefe.getId();
        if (personaRepository.existsByEmailIgnoreCaseAndIdNot(email, idActual)) {
            throw new ReglaNegocioException("jefeEmail", "Ese correo ya está registrado para otra persona");
        }
        if (jefe.getId() != null && !actualizarReferencias) {
            if (!jefe.getEmpresa().getId().equals(empresa.getId())) {
                throw new ReglaNegocioException("jefeRut", "El jefe directo ya está registrado en otra empresa");
            }
            return jefe;
        }

        jefe.setRut(rut);
        jefe.setNombre(form.getJefeNombre().trim());
        jefe.setApellido(form.getJefeApellido().trim());
        jefe.setCargo(form.getJefeCargo().trim());
        jefe.setEmail(email);
        jefe.setTelefono(vacioANull(form.getJefeTelefono()));
        jefe.setEmpresa(empresa);
        return jefeDirectoRepository.save(jefe);
    }

    private static String vacioANull(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }
}
