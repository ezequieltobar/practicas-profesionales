package cl.ipss.practicas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import cl.ipss.practicas.dto.CambioPractica;
import cl.ipss.practicas.model.Practica;
import cl.ipss.practicas.repository.PracticaRepository;
import cl.ipss.practicas.repository.UsuarioRepository;
import cl.ipss.practicas.validacion.RutValidator;

/**
 * Pruebas de integración: levantan la aplicación completa con H2 (perfil "test") y los datos de ejemplo,
 * y simulan solicitudes de cada perfil con MockMvc. @WithUserDetails inicia sesión como ese usuario.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PracticasApplicationTests {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private PracticaRepository practicaRepository;
    @Autowired
    private UsuarioRepository usuarioRepository;

    // ------------------------------------------------------------------ seguridad

    @Test
    void sinSesionSeRedirigeAlLogin() throws Exception {
        mvc.perform(get("/profesor/practicas"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    @WithUserDetails("estudiante1")
    void estudianteNoPuedeEntrarAlPerfilProfesor() throws Exception {
        mvc.perform(get("/profesor/practicas")).andExpect(status().isForbidden());
        mvc.perform(post("/profesor/practicas/1/eliminar").with(csrf())).andExpect(status().isForbidden());
    }

    // ------------------------------------------------------------------ perfil estudiante

    @Test
    @WithUserDetails("estudiante3")
    void estudianteAgregaYLeeSuPractica() throws Exception {
        mvc.perform(formulario(post("/estudiante/practicas"), "2027-03-01", "2027-06-30"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/estudiante/practicas"));

        Long estudianteId = idPersona("estudiante3");
        List<Practica> suyas = practicaRepository.findByEstudianteIdOrderByFechaInicioDesc(estudianteId);
        assertThat(suyas).hasSize(1);
        assertThat(suyas.get(0).getCreadoPor()).isEqualTo("estudiante3"); // auditoría: quién la creó

        mvc.perform(get("/estudiante/practicas/" + suyas.get(0).getId()))
                .andExpect(status().isOk())
                .andExpect(view().name("practicas/detalle"));
    }

    @Test
    @WithUserDetails("estudiante2")
    void estudianteNoVeLaPracticaDeOtro() throws Exception {
        Long practicaDeEstudiante1 = practicaRepository
                .findByEstudianteIdOrderByFechaInicioDesc(idPersona("estudiante1")).get(0).getId();
        mvc.perform(get("/estudiante/practicas/" + practicaDeEstudiante1)).andExpect(status().isNotFound());
    }

    @Test
    @WithUserDetails("estudiante1")
    void validacionesRechazanDatosIncorrectos() throws Exception {
        // Fechas invertidas
        mvc.perform(formulario(post("/estudiante/practicas"), "2027-08-30", "2027-08-01"))
                .andExpect(status().isOk())
                .andExpect(view().name("practicas/formulario"))
                .andExpect(model().attributeHasFieldErrors("practicaForm", "fechaTermino"));
        // RUT con dígito verificador incorrecto
        mvc.perform(formulario(post("/estudiante/practicas"), "2027-08-01", "2027-09-30").param("empresaRut", "76123456-1"))
                .andExpect(model().attributeHasFieldErrors("practicaForm", "empresaRut"));
        // Se superpone con la práctica de ejemplo del estudiante (enero a abril de 2026)
        mvc.perform(formulario(post("/estudiante/practicas"), "2026-03-01", "2026-06-30"))
                .andExpect(model().attributeHasFieldErrors("practicaForm", "fechaInicio"));
    }

    // ------------------------------------------------------------------ perfil profesor

    @Test
    @WithUserDetails("profesor1")
    void profesorAgregaActualizaYEliminaConHistorial() throws Exception {
        Long estudianteId = idPersona("estudiante2");

        // AGREGAR en nombre de un estudiante
        mvc.perform(formulario(post("/profesor/practicas"), "2027-01-10", "2027-04-10")
                        .param("estudianteId", estudianteId.toString()))
                .andExpect(status().is3xxRedirection());
        Practica creada = practicaRepository.findByEstudianteIdOrderByFechaInicioDesc(estudianteId).get(0);

        // ACTUALIZAR
        mvc.perform(formulario(post("/profesor/practicas/" + creada.getId()), "2027-01-10", "2027-05-10")
                        .param("estudianteId", estudianteId.toString())
                        .param("descripcionActividades", "Actividades actualizadas por el profesor supervisor."))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profesor/practicas/" + creada.getId()));
        assertThat(practicaRepository.findById(creada.getId()).orElseThrow().getModificadoPor()).isEqualTo("profesor1");

        // ELIMINAR
        mvc.perform(post("/profesor/practicas/" + creada.getId() + "/eliminar").with(csrf()))
                .andExpect(status().is3xxRedirection());
        assertThat(practicaRepository.findById(creada.getId())).isEmpty();

        // AUDITORÍA: se abre la página de auditoría del profesor (igual que en el navegador)
        // y se comprueba que Envers conservó las tres versiones: creación, modificación y eliminación.
        MvcResult pagina = mvc.perform(get("/profesor/auditoria"))
                .andExpect(status().isOk())
                .andExpect(view().name("profesor/auditoria"))
                .andReturn();
        @SuppressWarnings("unchecked")
        List<CambioPractica> todos = (List<CambioPractica>) pagina.getModelAndView().getModel().get("cambios");
        List<CambioPractica> cambios = todos.stream()
                .filter(c -> c.practicaId().equals(creada.getId())).toList();
        assertThat(cambios).extracting(CambioPractica::tipo)
                .containsExactlyInAnyOrder("Creación", "Modificación", "Eliminación");
        assertThat(cambios).allMatch(c -> "profesor1".equals(c.usuario()));
    }

    @Test
    void validadorDeRut() {
        assertThat(RutValidator.esValido("12.345.678-5")).isTrue();
        assertThat(RutValidator.esValido("15678432-k")).isTrue();
        assertThat(RutValidator.esValido("12345678-9")).isFalse();
        assertThat(RutValidator.normalizar("15.678.432-k")).isEqualTo("15678432-K");
    }

    // ------------------------------------------------------------------ utilidades

    private Long idPersona(String username) {
        return usuarioRepository.buscarConPersona(username).orElseThrow().getPersona().getId();
    }

    /** Un formulario de práctica válido; cada prueba cambia solo lo que necesita. */
    private MockHttpServletRequestBuilder formulario(MockHttpServletRequestBuilder solicitud, String inicio, String termino) {
        Long profesorId = idPersona("profesor2");
        return solicitud.with(csrf())
                .param("profesorSupervisorId", profesorId.toString())
                .param("fechaInicio", inicio)
                .param("fechaTermino", termino)
                .param("descripcionActividades", "Soporte técnico, mantención de equipos y documentación de procesos.")
                .param("empresaRut", "14.777.888-0")
                .param("empresaNombre", "Empresa de Pruebas SpA")
                .param("empresaDireccion", "Calle Falsa 123, Santiago")
                .param("empresaTelefono", "223334444")
                .param("jefeNombre", "Laura")
                .param("jefeApellido", "Gómez")
                .param("jefeRut", "18.999.000-6")
                .param("jefeCargo", "Jefa de Soporte")
                .param("jefeEmail", "lgomez@pruebas.cl")
                .param("jefeTelefono", "");
    }
}
