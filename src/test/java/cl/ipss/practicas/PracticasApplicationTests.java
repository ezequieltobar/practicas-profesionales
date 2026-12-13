package cl.ipss.practicas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import cl.ipss.practicas.dto.CambioPractica;
import cl.ipss.practicas.model.Empresa;
import cl.ipss.practicas.model.Practica;
import cl.ipss.practicas.repository.EmpresaRepository;
import cl.ipss.practicas.repository.PersonaRepository;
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
    @Autowired
    private EmpresaRepository empresaRepository;
    @Autowired
    private PersonaRepository personaRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    // ------------------------------------------------------------------ seguridad

    @Test
    void sinSesionSeRedirigeAlLogin() throws Exception {
        mvc.perform(get("/profesor/practicas"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    void loginValidaBCryptYRedirigeSegunRol() throws Exception {
        String hash = usuarioRepository.findByUsername("estudiante1").orElseThrow().getPassword();
        assertThat(hash).startsWith("$2").isNotEqualTo("estudiante123");
        assertThat(passwordEncoder.matches("estudiante123", hash)).isTrue();
        mvc.perform(post("/login").with(csrf()).param("username", "estudiante1").param("password", "incorrecta"))
                .andExpect(redirectedUrl("/login?error"));
        MockHttpSession estudiante = iniciarSesion("estudiante1", "estudiante123");
        mvc.perform(get("/").session(estudiante)).andExpect(redirectedUrl("/estudiante/practicas"));
        MockHttpSession profesor = iniciarSesion("profesor1", "profesor123");
        mvc.perform(get("/").session(profesor)).andExpect(redirectedUrl("/profesor/practicas"));
        mvc.perform(get("/estudiante/practicas").session(profesor)).andExpect(status().isForbidden());
    }

    @Test
    void registroYLogoutRequierenCsrfYLogoutInvalidaLaSesion() throws Exception {
        MockHttpSession sesion = iniciarSesion("estudiante1", "estudiante123");
        long total = practicaRepository.count();
        mvc.perform(get("/estudiante/practicas/nueva").session(sesion))
                .andExpect(content().string(containsString("Camila Rojas")))
                .andExpect(content().string(containsString("name=\"_csrf\"")));
        mvc.perform(post("/estudiante/practicas").session(sesion)).andExpect(status().isForbidden());
        mvc.perform(post("/logout").session(sesion)).andExpect(status().isForbidden());
        mvc.perform(get("/estudiante/practicas").session(sesion)).andExpect(status().isOk());
        mvc.perform(post("/logout").session(sesion).with(csrf())).andExpect(redirectedUrl("/login?salir"));
        assertThat(sesion.isInvalid()).isTrue();
        assertThat(practicaRepository.count()).isEqualTo(total);
    }

    @Test
    @WithUserDetails("estudiante1")
    void estudianteNoPuedeEntrarAlPerfilProfesor() throws Exception {
        Practica propia = practicaRepository.findByEstudianteIdOrderByFechaInicioDesc(idPersona("estudiante1")).get(0);
        String profesor = "/profesor/practicas/" + propia.getId();
        String estudiante = "/estudiante/practicas/" + propia.getId();
        long total = practicaRepository.count();
        mvc.perform(get("/profesor/practicas")).andExpect(status().isForbidden());
        mvc.perform(get(profesor + "/editar")).andExpect(status().isForbidden());
        mvc.perform(post(profesor).with(csrf())).andExpect(status().isForbidden());
        mvc.perform(post(profesor + "/eliminar").with(csrf())).andExpect(status().isForbidden());
        mvc.perform(post(estudiante).with(csrf())).andExpect(status().isMethodNotAllowed());
        mvc.perform(put(estudiante).with(csrf())).andExpect(status().isMethodNotAllowed());
        mvc.perform(delete(estudiante).with(csrf())).andExpect(status().isMethodNotAllowed());
        assertThat(practicaRepository.count()).isEqualTo(total);
        assertThat(practicaRepository.findById(propia.getId()).orElseThrow().getFechaTermino())
                .isEqualTo(propia.getFechaTermino());
    }

    // ------------------------------------------------------------------ perfil estudiante

    @Test
    @WithUserDetails("estudiante3")
    void estudianteAgregaYLeeSuPractica() throws Exception {
        mvc.perform(formulario(post("/estudiante/practicas"), "2027-03-01", "2027-06-30")
                        .param("id", "1").param("estudianteId", idPersona("estudiante1").toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/estudiante/practicas"));

        Long estudianteId = idPersona("estudiante3");
        List<Practica> suyas = practicaRepository.findByEstudianteIdOrderByFechaInicioDesc(estudianteId);
        assertThat(suyas).hasSize(1);
        assertThat(suyas.get(0).getCreadoPor()).isEqualTo("estudiante3"); // auditoría: quién la creó
        mvc.perform(get("/estudiante/practicas").param("estudianteId", idPersona("estudiante1").toString()))
                .andExpect(model().attribute("practicas", hasSize(1)))
                .andExpect(content().string(containsString("Empresa de Pruebas SpA")));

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
        long practicas = practicaRepository.count();
        long empresas = empresaRepository.count();
        long personas = personaRepository.count();
        // Fechas invertidas
        mvc.perform(formulario(post("/estudiante/practicas"), "2027-08-30", "2027-08-01"))
                .andExpect(status().isOk())
                .andExpect(view().name("practicas/formulario"))
                .andExpect(model().attributeHasFieldErrors("practicaForm", "fechaTermino"));
        // RUT con dígito verificador incorrecto
        mvc.perform(formulario(post("/estudiante/practicas"), "2027-08-01", "2027-09-30")
                        .with(req -> { req.setParameter("empresaRut", "76123456-1"); return req; }))
                .andExpect(model().attributeHasFieldErrors("practicaForm", "empresaRut"));
        // Se superpone con la práctica de ejemplo del estudiante (enero a abril de 2026)
        mvc.perform(formulario(post("/estudiante/practicas"), "2026-03-01", "2026-06-30"))
                .andExpect(model().attributeHasFieldErrors("practicaForm", "fechaInicio"));
        mvc.perform(formulario(post("/estudiante/practicas"), "2026-04-30", "2026-06-30"))
                .andExpect(model().attributeHasFieldErrors("practicaForm", "fechaInicio"));
        mvc.perform(formulario(post("/estudiante/practicas"), "2027-01-01", "2028-01-02"))
                .andExpect(model().attributeHasFieldErrors("practicaForm", "fechaTermino"));
        mvc.perform(formulario(post("/estudiante/practicas"), "fecha-invalida", "2027-09-30").with(req -> {
                    req.setParameter("empresaNombre", "");
                    req.setParameter("jefeEmail", "sin-arroba");
                    req.setParameter("empresaTelefono", "123");
                    req.setParameter("jefeTelefono", "abc");
                    req.setParameter("profesorSupervisorId", "");
                    return req;
                }))
                .andExpect(model().attributeHasFieldErrors("practicaForm", "empresaNombre", "jefeEmail",
                        "empresaTelefono", "jefeTelefono", "fechaInicio", "profesorSupervisorId"))
                .andExpect(content().string(containsString("Ingresa una fecha de inicio válida.")))
                .andExpect(content().string(containsString("Calle Falsa 123, Santiago")));
        assertThat(practicaRepository.count()).isEqualTo(practicas);
        assertThat(empresaRepository.count()).isEqualTo(empresas);
        assertThat(personaRepository.count()).isEqualTo(personas);
    }

    @Test
    @WithUserDetails("estudiante2")
    void reutilizaEmpresaYJefeSinSobrescribirDatosCompartidos() throws Exception {
        Empresa original = empresaRepository.findByRut("76123456-0").orElseThrow();
        var jefeOriginal = personaRepository.findByRut("15678432-K").orElseThrow();
        mvc.perform(formulario(post("/estudiante/practicas"), "2030-03-01", "2030-06-30").with(req -> {
                    req.setParameter("empresaRut", "76.123.456-0");
                    req.setParameter("jefeRut", "15.678.432-k");
                    req.setParameter("jefeEmail", "otro-correo@pruebas.cl");
                    return req;
                }))
                .andExpect(redirectedUrl("/estudiante/practicas"));
        Practica creada = practicaRepository.findByEstudianteIdOrderByFechaInicioDesc(idPersona("estudiante2")).get(0);
        assertThat(creada.getEmpresa().getId()).isEqualTo(original.getId());
        assertThat(creada.getJefeDirecto().getId()).isEqualTo(jefeOriginal.getId());
        assertThat(empresaRepository.findByRut("76123456-0").orElseThrow().getNombre()).isEqualTo(original.getNombre());
        assertThat(personaRepository.findByRut("15678432-K").orElseThrow().getEmail()).isEqualTo(jefeOriginal.getEmail());
    }

    @Test
    @WithUserDetails("estudiante1")
    void rechazaJefeDeOtraEmpresaYRevierteAltaDeEmpresa() throws Exception {
        long practicas = practicaRepository.count();
        long empresas = empresaRepository.count();
        long personas = personaRepository.count();
        mvc.perform(formulario(post("/estudiante/practicas"), "2031-03-01", "2031-06-30").with(req -> {
                    req.setParameter("empresaRut", "77888999-4");
                    req.setParameter("jefeRut", "15678432-K");
                    req.setParameter("jefeEmail", "rperez@serviciosdelsur.cl");
                    return req;
                }))
                .andExpect(model().attributeHasFieldErrors("practicaForm", "jefeRut"))
                .andExpect(content().string(containsString("El jefe directo ya está registrado en otra empresa")));
        mvc.perform(formulario(post("/estudiante/practicas"), "2031-03-01", "2031-06-30").with(req -> {
                    req.setParameter("empresaRut", "12345678-5");
                    req.setParameter("jefeRut", "15678432-K");
                    req.setParameter("jefeEmail", "rperez@serviciosdelsur.cl");
                    return req;
                }))
                .andExpect(model().attributeHasFieldErrors("practicaForm", "jefeRut"));
        assertThat(empresaRepository.findByRut("12345678-5")).isEmpty();
        assertThat(empresaRepository.count()).isEqualTo(empresas);
        assertThat(personaRepository.count()).isEqualTo(personas);
        assertThat(practicaRepository.count()).isEqualTo(practicas);
    }

    @Test
    void dosRegistrosSimultaneosDelMismoEstudianteSoloGuardanUnaPractica() throws Exception {
        MockHttpSession primeraSesion = iniciarSesion("estudiante1", "estudiante123");
        MockHttpSession segundaSesion = iniciarSesion("estudiante1", "estudiante123");
        long total = practicaRepository.count();
        CountDownLatch salida = new CountDownLatch(1);
        var primeraSolicitud = formulario(post("/estudiante/practicas"), "2040-03-01", "2040-06-30")
                .session(primeraSesion);
        var segundaSolicitud = formulario(post("/estudiante/practicas"), "2040-03-01", "2040-06-30")
                .session(segundaSesion);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var primera = executor.submit(() -> {
                salida.await();
                return mvc.perform(primeraSolicitud).andReturn();
            });
            var segunda = executor.submit(() -> {
                salida.await();
                return mvc.perform(segundaSolicitud).andReturn();
            });
            salida.countDown();
            List<MvcResult> resultados = List.of(primera.get(20, TimeUnit.SECONDS), segunda.get(20, TimeUnit.SECONDS));
            assertThat(resultados).extracting(r -> r.getResponse().getStatus()).containsExactlyInAnyOrder(200, 302);
            assertThat(resultados.stream().filter(r -> r.getResponse().getStatus() == 200).findFirst().orElseThrow()
                    .getResponse().getContentAsString()).contains("El estudiante ya tiene otra práctica registrada");
        }
        assertThat(practicaRepository.count()).isEqualTo(total + 1);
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
        Practica creada = practicaRepository.findByEstudianteIdOrderByFechaInicioDesc(estudianteId).stream()
                .filter(p -> p.getFechaInicio().equals(LocalDate.of(2027, 1, 10)))
                .findFirst().orElseThrow();

        // ACTUALIZAR
        mvc.perform(formulario(post("/profesor/practicas/" + creada.getId()), "2027-01-10", "2027-05-10")
                        .param("estudianteId", estudianteId.toString())
                        .with(req -> {
                            req.setParameter("descripcionActividades", "Actividades actualizadas por el profesor supervisor.");
                            return req;
                        }))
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
    @WithUserDetails("profesor1")
    void profesorBuscaPracticasPorTextoYEstudiante() throws Exception {
        long conAndes = practicaRepository.findAllByOrderByFechaInicioDesc().stream()
                .filter(p -> p.getEmpresa().getNombre().toLowerCase().contains("andes"))
                .count();
        assertThat(conAndes).isGreaterThan(0);

        // Búsqueda por texto (sin distinguir mayúsculas) sobre la empresa.
        mvc.perform(get("/profesor/practicas").param("q", "ANDES"))
                .andExpect(status().isOk())
                .andExpect(view().name("profesor/lista"))
                .andExpect(model().attribute("practicas", hasSize((int) conAndes)))
                .andExpect(content().string(containsString("Constructora Andes SpA")));

        // Sin coincidencias: la lista queda vacía.
        mvc.perform(get("/profesor/practicas").param("q", "texto-que-no-existe-123"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("practicas", hasSize(0)));

        // Búsqueda combinada: texto + filtro por estudiante.
        Long estudiante2 = idPersona("estudiante2");
        mvc.perform(get("/profesor/practicas").param("estudianteId", estudiante2.toString()).param("q", "andes"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("practicas", hasSize(1)));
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

    private MockHttpSession iniciarSesion(String usuario, String clave) throws Exception {
        return (MockHttpSession) mvc.perform(post("/login").with(csrf())
                        .param("username", usuario).param("password", clave))
                .andExpect(redirectedUrl("/"))
                .andReturn().getRequest().getSession(false);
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
