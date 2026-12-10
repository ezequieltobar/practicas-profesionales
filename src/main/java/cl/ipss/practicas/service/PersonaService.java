package cl.ipss.practicas.service;

import java.util.List;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.ipss.practicas.model.Estudiante;
import cl.ipss.practicas.model.Profesor;
import cl.ipss.practicas.repository.EstudianteRepository;
import cl.ipss.practicas.repository.ProfesorRepository;
import cl.ipss.practicas.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;

/** Consultas de personas que necesitan las pantallas: listas para los selectores y el estudiante de la sesión. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PersonaService {

    private final UsuarioRepository usuarioRepository;
    private final EstudianteRepository estudianteRepository;
    private final ProfesorRepository profesorRepository;

    /** El estudiante asociado al usuario que inició sesión. */
    public Estudiante estudianteActual(String username) {
        return usuarioRepository.buscarConPersona(username)
                .map(usuario -> usuario.getPersona())
                .filter(Estudiante.class::isInstance)
                .map(Estudiante.class::cast)
                .orElseThrow(() -> new AccessDeniedException("El usuario no corresponde a un estudiante"));
    }

    public List<Estudiante> listarEstudiantes() {
        return estudianteRepository.findAllByOrderByApellidoAscNombreAsc();
    }

    public List<Profesor> listarProfesores() {
        return profesorRepository.findAllByOrderByApellidoAscNombreAsc();
    }
}
