package cl.ipss.practicas.config;

import java.time.LocalDate;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import cl.ipss.practicas.model.Empresa;
import cl.ipss.practicas.model.Estudiante;
import cl.ipss.practicas.model.JefeDirecto;
import cl.ipss.practicas.model.Persona;
import cl.ipss.practicas.model.Practica;
import cl.ipss.practicas.model.Profesor;
import cl.ipss.practicas.model.Rol;
import cl.ipss.practicas.model.Usuario;
import cl.ipss.practicas.repository.EmpresaRepository;
import cl.ipss.practicas.repository.EstudianteRepository;
import cl.ipss.practicas.repository.JefeDirectoRepository;
import cl.ipss.practicas.repository.PracticaRepository;
import cl.ipss.practicas.repository.ProfesorRepository;
import cl.ipss.practicas.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;

/**
 * Carga datos de ejemplo la primera vez que se inicia la aplicación (si la tabla usuarios está vacía):
 * 2 profesores, 3 estudiantes, 2 empresas con su jefe directo y 2 prácticas.
 *
 * Usuarios de prueba (usuario / contraseña):
 *   profesor1 / profesor123      profesor2 / profesor123
 *   estudiante1 / estudiante123  estudiante2 / estudiante123  estudiante3 / estudiante123
 *
 * Todos los RUT son ficticios, pero con dígito verificador válido.
 */
@Component
@RequiredArgsConstructor
public class DatosIniciales implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DatosIniciales.class);

    private final UsuarioRepository usuarioRepository;
    private final ProfesorRepository profesorRepository;
    private final EstudianteRepository estudianteRepository;
    private final EmpresaRepository empresaRepository;
    private final JefeDirectoRepository jefeDirectoRepository;
    private final PracticaRepository practicaRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        if (usuarioRepository.count() > 0) {
            return; // la base ya tiene datos: no se vuelve a cargar nada
        }

        Profesor munoz = profesor("Patricia", "Muñoz", "12345678-5", "patricia.munoz@colegio.cl", "Electricidad");
        Profesor vidal = profesor("Andrés", "Vidal", "13444555-6", "andres.vidal@colegio.cl", "Programación");

        Estudiante rojas = estudiante("Camila", "Rojas", "21333444-1", "camila.rojas@alumnos.cl", "Técnico en Programación", 2025);
        Estudiante fuentes = estudiante("Matías", "Fuentes", "20111222-2", "matias.fuentes@alumnos.cl", "Técnico en Electricidad", 2025);
        Estudiante soto = estudiante("Valentina", "Soto", "22444555-5", "valentina.soto@alumnos.cl", "Técnico en Programación", 2025);

        crearUsuario("profesor1", "profesor123", Rol.PROFESOR, munoz);
        crearUsuario("profesor2", "profesor123", Rol.PROFESOR, vidal);
        crearUsuario("estudiante1", "estudiante123", Rol.ESTUDIANTE, rojas);
        crearUsuario("estudiante2", "estudiante123", Rol.ESTUDIANTE, fuentes);
        crearUsuario("estudiante3", "estudiante123", Rol.ESTUDIANTE, soto);

        Empresa informatica = empresa("76123456-0", "Servicios Informáticos del Sur Ltda.", "Av. Libertad 1450, Valparaíso", "322456789", "Informática");
        Empresa andes = empresa("77888999-4", "Constructora Andes SpA", "Camino El Alba 980, Las Condes", "228765432", "Construcción");

        JefeDirecto perez = jefe("Rodrigo", "Pérez", "15678432-K", "rperez@serviciosdelsur.cl", "Jefe de Desarrollo", informatica);
        JefeDirecto castro = jefe("Daniela", "Castro", "16555666-6", "dcastro@constructoraandes.cl", "Supervisora Eléctrica", andes);

        practica(rojas, informatica, perez, vidal, LocalDate.of(2026, 1, 5), LocalDate.of(2026, 4, 30),
                "Apoyo en el desarrollo y mantención de una aplicación web interna, pruebas de software y documentación de requerimientos.");
        practica(fuentes, andes, castro, munoz, LocalDate.of(2026, 1, 12), LocalDate.of(2026, 5, 15),
                "Instalaciones eléctricas domiciliarias en obra, lectura de planos y mantención preventiva de tableros eléctricos.");

        log.info("Datos de ejemplo cargados: 2 profesores, 3 estudiantes, 2 empresas y 2 prácticas.");
    }

    private Profesor profesor(String nombre, String apellido, String rut, String email, String especialidad) {
        Profesor p = new Profesor();
        datosPersona(p, nombre, apellido, rut, email);
        p.setEspecialidad(especialidad);
        return profesorRepository.save(p);
    }

    private Estudiante estudiante(String nombre, String apellido, String rut, String email, String carrera, int egreso) {
        Estudiante e = new Estudiante();
        datosPersona(e, nombre, apellido, rut, email);
        e.setCarrera(carrera);
        e.setAnioEgreso(egreso);
        return estudianteRepository.save(e);
    }

    private JefeDirecto jefe(String nombre, String apellido, String rut, String email, String cargo, Empresa empresa) {
        JefeDirecto j = new JefeDirecto();
        datosPersona(j, nombre, apellido, rut, email);
        j.setCargo(cargo);
        j.setEmpresa(empresa);
        return jefeDirectoRepository.save(j);
    }

    private static void datosPersona(Persona p, String nombre, String apellido, String rut, String email) {
        p.setNombre(nombre);
        p.setApellido(apellido);
        p.setRut(rut);
        p.setEmail(email);
        p.setTelefono("912345678");
    }

    private Empresa empresa(String rut, String nombre, String direccion, String telefono, String rubro) {
        Empresa e = new Empresa();
        e.setRut(rut);
        e.setNombre(nombre);
        e.setDireccion(direccion);
        e.setTelefono(telefono);
        e.setRubro(rubro);
        return empresaRepository.save(e);
    }

    private void crearUsuario(String username, String clave, Rol rol, Persona persona) {
        Usuario u = new Usuario();
        u.setUsername(username);
        u.setPassword(passwordEncoder.encode(clave));
        u.setRol(rol);
        u.setPersona(persona);
        usuarioRepository.save(u);
    }

    private void practica(Estudiante estudiante, Empresa empresa, JefeDirecto jefe, Profesor profesor,
            LocalDate inicio, LocalDate termino, String descripcion) {
        Practica p = new Practica();
        p.setEstudiante(estudiante);
        p.setEmpresa(empresa);
        p.setJefeDirecto(jefe);
        p.setProfesorSupervisor(profesor);
        p.setFechaInicio(inicio);
        p.setFechaTermino(termino);
        p.setDescripcionActividades(descripcion);
        practicaRepository.save(p);
    }
}
