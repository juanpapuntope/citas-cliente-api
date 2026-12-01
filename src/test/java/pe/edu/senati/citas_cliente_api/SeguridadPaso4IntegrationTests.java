package pe.edu.senati.citas_cliente_api;

import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.senati.citas_cliente_api.auth.entity.Usuario;
import pe.edu.senati.citas_cliente_api.auth.repository.UsuarioRepository;
import pe.edu.senati.citas_cliente_api.seguridad.JwtService;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("demo")
@Transactional
class SeguridadPaso4IntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Test
    void tokenDeAnaSoloAccedeASusPropiosRecursos200Y403() throws Exception {
        String authAna = bearerToken("ana.quispe@correo.com", 13L, 1L);

        mockMvc.perform(get("/api/clientes/1").header("Authorization", authAna))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));

        mockMvc.perform(get("/api/clientes/2").header("Authorization", authAna))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/clientes/2/citas").header("Authorization", authAna))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/clientes/2/citas/proximas").header("Authorization", authAna))
                .andExpect(status().isForbidden());
    }

    @Test
    void reservarConTokenDeAnaIgnoraClienteIdDelBodyYUsaElDelToken() throws Exception {
        String authAna = bearerToken("ana.quispe@correo.com", 13L, 1L);
        LocalDate miercolesFuturo = LocalDate.now()
                .plusWeeks(4)
                .with(TemporalAdjusters.nextOrSame(DayOfWeek.WEDNESDAY));
        LocalDateTime horaLibre = LocalDateTime.of(miercolesFuturo, LocalTime.of(8, 0));

        mockMvc.perform(post("/api/citas")
                        .header("Authorization", authAna)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "clienteId": 2,
                                  "terapistaId": 1,
                                  "servicioId": 1,
                                  "horaProgramada": "%s"
                                }
                                """.formatted(horaLibre)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.clienteId").value(1))
                .andExpect(jsonPath("$.estado").value("RESERVADA"));
    }

    @Test
    void tokenDeLuisNoPuedeVerNiCancelarCita27DeAna() throws Exception {
        String authLuis = bearerToken("luis.mendoza@correo.com", 14L, 2L);

        MvcResult verResult = mockMvc.perform(get("/api/citas/27")
                        .header("Authorization", authLuis))
                .andExpect(status().isForbidden())
                .andReturn();
        assertEquals("Esta cita no es tuya", verResult.getResponse().getErrorMessage());

        MvcResult cancelarResult = mockMvc.perform(patch("/api/citas/27/cancelar")
                        .header("Authorization", authLuis)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "clienteId": 2
                                }
                                """))
                .andExpect(status().isForbidden())
                .andReturn();
        assertEquals("Esta cita no es tuya", cancelarResult.getResponse().getErrorMessage());
    }

    @Test
    void registroDevuelveTokenYGuardaPasswordConBCrypt() throws Exception {
        mockMvc.perform(post("/api/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombres": "Lucía",
                                  "apellidos": "Vargas Paredes",
                                  "dni": "79887766",
                                  "fechaNacimiento": "1996-04-12",
                                  "telefono": "987111222",
                                  "email": "lucia.vargas@correo.com",
                                  "password": "ClaveSegura123"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token", notNullValue()))
                .andExpect(jsonPath("$.rol").value("CLIENTE"));

        Usuario usuario = usuarioRepository.findByEmail("lucia.vargas@correo.com").orElseThrow();
        assertTrue(usuario.getPassword().startsWith("$2a$"));
    }

    private String bearerToken(String email, Long usuarioId, Long clienteId) {
        return "Bearer " + jwtService.generar(
                email,
                Map.of("usuarioId", usuarioId, "rol", "CLIENTE", "clienteId", clienteId));
    }
}
