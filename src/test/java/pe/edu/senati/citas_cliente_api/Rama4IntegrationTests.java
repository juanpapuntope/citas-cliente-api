package pe.edu.senati.citas_cliente_api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.senati.citas_cliente_api.seguridad.JwtService;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("demo")
@Transactional
class Rama4IntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Test
    void cancelarCita27ConClienteAjenoDevuelve403EInexistente404() throws Exception {
        mockMvc.perform(patchConAuthLuis("/api/citas/27/cancelar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "clienteId": 2
                                }
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(patchConAuth("/api/citas/999/cancelar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "clienteId": 1
                                }
                                """))
                .andExpect(status().isNotFound());
    }

    @Test
    void reprogramarCita27AHoraLibreYAlMismoRangoSinContarPropiaCitaDevuelve200() throws Exception {
        // Cita 27 es de Ana (cliente 1), terapista 3, servicio 3 (45 min), día +2 (si domingo, +3) a las 10:30
        LocalDate fechaCita27 = fechaSinDomingo(LocalDate.now().plusDays(2));
        LocalDateTime horaSolapadaConsigoMisma = LocalDateTime.of(fechaCita27, LocalTime.of(10, 45));

        mockMvc.perform(patchConAuth("/api/citas/27/reprogramar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "clienteId": 1,
                                  "horaProgramada": "%s"
                                }
                                """.formatted(horaSolapadaConsigoMisma)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(27))
                .andExpect(jsonPath("$.estado").value("RESERVADA"))
                .andExpect(jsonPath("$.horaProgramada").value(fechaCita27 + "T10:45:00"));

        LocalDate miercolesFuturo = LocalDate.now()
                .plusWeeks(3)
                .with(TemporalAdjusters.nextOrSame(DayOfWeek.WEDNESDAY));

        mockMvc.perform(patchConAuth("/api/citas/27/reprogramar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "clienteId": 1,
                                  "horaProgramada": "%s"
                                }
                                """.formatted(LocalDateTime.of(miercolesFuturo, LocalTime.of(9, 30)))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(27))
                .andExpect(jsonPath("$.estado").value("RESERVADA"))
                .andExpect(jsonPath("$.horaProgramada").value(miercolesFuturo + "T09:30:00"));
    }

    @Test
    void reprogramarCitaReglas400Y403Y409() throws Exception {
        LocalDate miercolesFuturo = LocalDate.now()
                .plusWeeks(3)
                .with(TemporalAdjusters.nextOrSame(DayOfWeek.WEDNESDAY));
        LocalDate proximoDomingo = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.SUNDAY));
        // Cita 32 en data.sql: terapista 3, servicio 3 (45 min), día +5 (o lunes si domingo) a las 08:30
        LocalDate fechaCita32 = fechaSinDomingo(LocalDate.now().plusDays(5));

        // Otro cliente -> 403
        mockMvc.perform(patchConAuthLuis("/api/citas/27/reprogramar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "clienteId": 2,
                                  "horaProgramada": "%s"
                                }
                                """.formatted(LocalDateTime.of(miercolesFuturo, LocalTime.of(9, 30)))))
                .andExpect(status().isForbidden());

        // Fecha pasada -> 400
        mockMvc.perform(patchConAuth("/api/citas/27/reprogramar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "clienteId": 1,
                                  "horaProgramada": "2020-01-15T09:30:00"
                                }
                                """))
                .andExpect(status().isBadRequest());

        // Domingo (sin horario) -> 400
        mockMvc.perform(patchConAuth("/api/citas/27/reprogramar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "clienteId": 1,
                                  "horaProgramada": "%s"
                                }
                                """.formatted(LocalDateTime.of(proximoDomingo, LocalTime.of(9, 30)))))
                .andExpect(status().isBadRequest());

        // Fuera de horario (13:30 + 45 min = 14:15 > 14:00) -> 400
        mockMvc.perform(patchConAuth("/api/citas/27/reprogramar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "clienteId": 1,
                                  "horaProgramada": "%s"
                                }
                                """.formatted(LocalDateTime.of(miercolesFuturo, LocalTime.of(13, 30)))))
                .andExpect(status().isBadRequest());

        // Cruce con cita 32 (08:30 a 09:15) de la misma terapista 3 -> 409
        mockMvc.perform(patchConAuth("/api/citas/27/reprogramar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "clienteId": 1,
                                  "horaProgramada": "%s"
                                }
                                """.formatted(LocalDateTime.of(fechaCita32, LocalTime.of(8, 45)))))
                .andExpect(status().isConflict());

        // Cita ATENDIDA (18) no se puede reprogramar -> 409
        mockMvc.perform(patchConAuth("/api/citas/18/reprogramar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "clienteId": 1,
                                  "horaProgramada": "%s"
                                }
                                """.formatted(LocalDateTime.of(miercolesFuturo, LocalTime.of(9, 30)))))
                .andExpect(status().isConflict());
    }

    @Test
    void cancelarCita27YVolverACancelarDevuelve200YLuego409() throws Exception {
        mockMvc.perform(patchConAuth("/api/citas/27/cancelar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "clienteId": 1
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(27))
                .andExpect(jsonPath("$.estado").value("CANCELADA"));

        mockMvc.perform(patchConAuth("/api/citas/27/cancelar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "clienteId": 1
                                }
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void valorarCita18YRepetirYValidarReglas400Y403Y409() throws Exception {
        // Valoración fuera de rango (7) -> 400
        mockMvc.perform(patchConAuth("/api/citas/18/valorar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "clienteId": 1,
                                  "valoracion": 7
                                }
                                """))
                .andExpect(status().isBadRequest());

        // Otro cliente -> 403
        mockMvc.perform(patchConAuthLuis("/api/citas/18/valorar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "clienteId": 2,
                                  "valoracion": 5
                                }
                                """))
                .andExpect(status().isForbidden());

        // Cita 27 RESERVADA no se puede valorar -> 409
        mockMvc.perform(patchConAuth("/api/citas/27/valorar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "clienteId": 1,
                                  "valoracion": 5
                                }
                                """))
                .andExpect(status().isConflict());

        // Cita 22 ya está valorada -> 409
        mockMvc.perform(patchConAuth("/api/citas/22/valorar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "clienteId": 1,
                                  "valoracion": 5
                                }
                                """))
                .andExpect(status().isConflict());

        // Cita 18 ATENDIDA sin valoración -> 200 y luego 409 al repetir
        mockMvc.perform(patchConAuth("/api/citas/18/valorar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "clienteId": 1,
                                  "valoracion": 5
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(18))
                .andExpect(jsonPath("$.estado").value("ATENDIDA"))
                .andExpect(jsonPath("$.valoracion").value(5));

        mockMvc.perform(patchConAuth("/api/citas/18/valorar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "clienteId": 1,
                                  "valoracion": 4
                                }
                                """))
                .andExpect(status().isConflict());
    }

    private MockHttpServletRequestBuilder patchConAuth(String url) {
        String token = jwtService.generar(
                "ana.quispe@correo.com",
                Map.of("usuarioId", 13L, "rol", "CLIENTE", "clienteId", 1L));
        return patch(url).header("Authorization", "Bearer " + token);
    }

    private MockHttpServletRequestBuilder patchConAuthLuis(String url) {
        String token = jwtService.generar(
                "luis.mendoza@correo.com",
                Map.of("usuarioId", 14L, "rol", "CLIENTE", "clienteId", 2L));
        return patch(url).header("Authorization", "Bearer " + token);
    }

    private LocalDate fechaSinDomingo(LocalDate fecha) {
        return fecha.getDayOfWeek() == DayOfWeek.SUNDAY ? fecha.plusDays(1) : fecha;
    }
}
