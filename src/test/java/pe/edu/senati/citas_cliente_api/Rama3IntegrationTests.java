package pe.edu.senati.citas_cliente_api;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.senati.citas_cliente_api.seguridad.JwtService;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("demo")
@Transactional
class Rama3IntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtService jwtService;

    @Test
    void reservarHoraLibreDevuelve201YRepetirMismaHoraDevuelve409() throws Exception {
        LocalDate miercolesFuturo = LocalDate.now()
                .plusWeeks(4)
                .with(TemporalAdjusters.nextOrSame(DayOfWeek.WEDNESDAY));
        LocalDateTime horaLibre = LocalDateTime.of(miercolesFuturo, LocalTime.of(8, 0));

        MvcResult resultado = mockMvc.perform(postConAuth("/api/citas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "clienteId": 1,
                                  "terapistaId": 1,
                                  "servicioId": 1,
                                  "horaProgramada": "%s"
                                }
                                """.formatted(horaLibre)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.clienteId").value(1))
                .andExpect(jsonPath("$.terapistaId").value(1))
                .andExpect(jsonPath("$.servicioId").value(1))
                .andExpect(jsonPath("$.horaProgramada").value(miercolesFuturo + "T08:00:00"))
                .andExpect(jsonPath("$.estado").value("RESERVADA"))
                .andExpect(jsonPath("$.horaInicio", nullValue()))
                .andExpect(jsonPath("$.horaFin", nullValue()))
                .andExpect(jsonPath("$.valoracion", nullValue()))
                .andReturn();

        long citaId = objectMapper.readTree(resultado.getResponse().getContentAsString()).get("id").asLong();

        // Consultar la cita recién creada por ID -> 200
        mockMvc.perform(getConAuth("/api/citas/" + citaId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(citaId))
                .andExpect(jsonPath("$.estado").value("RESERVADA"));

        // Misma hora otra vez -> 409
        mockMvc.perform(postConAuth("/api/citas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "clienteId": 1,
                                  "terapistaId": 1,
                                  "servicioId": 1,
                                  "horaProgramada": "%s"
                                }
                                """.formatted(horaLibre)))
                .andExpect(status().isConflict());

        // Cruce parcial (servicio 1 dura 50 min: 08:00-08:50, intentar 08:30) -> 409
        mockMvc.perform(postConAuth("/api/citas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "clienteId": 1,
                                  "terapistaId": 1,
                                  "servicioId": 1,
                                  "horaProgramada": "%s"
                                }
                                """.formatted(LocalDateTime.of(miercolesFuturo, LocalTime.of(8, 30)))))
                .andExpect(status().isConflict());
    }

    @Test
    void reservarReglasDeValidacionDevuelven400() throws Exception {
        LocalDate miercolesFuturo = LocalDate.now()
                .plusWeeks(4)
                .with(TemporalAdjusters.nextOrSame(DayOfWeek.WEDNESDAY));
        LocalDate proximoDomingo = LocalDate.now()
                .plusWeeks(2)
                .with(TemporalAdjusters.next(DayOfWeek.SUNDAY));

        // Fecha pasada -> 400
        mockMvc.perform(postConAuth("/api/citas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "clienteId": 1,
                                  "terapistaId": 1,
                                  "servicioId": 1,
                                  "horaProgramada": "2020-01-15T08:00:00"
                                }
                                """))
                .andExpect(status().isBadRequest());

        // Cliente inexistente -> 400
        mockMvc.perform(postConAuth("/api/citas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "clienteId": 999,
                                  "terapistaId": 1,
                                  "servicioId": 1,
                                  "horaProgramada": "%s"
                                }
                                """.formatted(LocalDateTime.of(miercolesFuturo, LocalTime.of(8, 0)))))
                .andExpect(status().isBadRequest());

        // Terapista 2 con servicio 1 (no lo atiende) -> 400
        mockMvc.perform(postConAuth("/api/citas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "clienteId": 1,
                                  "terapistaId": 2,
                                  "servicioId": 1,
                                  "horaProgramada": "%s"
                                }
                                """.formatted(LocalDateTime.of(miercolesFuturo, LocalTime.of(14, 0)))))
                .andExpect(status().isBadRequest());

        // Domingo (fuera de horario) -> 400
        mockMvc.perform(postConAuth("/api/citas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "clienteId": 1,
                                  "terapistaId": 1,
                                  "servicioId": 1,
                                  "horaProgramada": "%s"
                                }
                                """.formatted(LocalDateTime.of(proximoDomingo, LocalTime.of(8, 0)))))
                .andExpect(status().isBadRequest());

        // Fuera del horario de la terapista 1 (termina a las 14:00, 13:30 + 50m = 14:20) -> 400
        mockMvc.perform(postConAuth("/api/citas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "clienteId": 1,
                                  "terapistaId": 1,
                                  "servicioId": 1,
                                  "horaProgramada": "%s"
                                }
                                """.formatted(LocalDateTime.of(miercolesFuturo, LocalTime.of(13, 30)))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void obtenerCitaPorIdInexistenteDevuelve404() throws Exception {
        mockMvc.perform(getConAuth("/api/citas/999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void listarCitasDelCliente1ConYSinEstadoYProximasDevuelven200() throws Exception {
        // Todas las citas del cliente 1, más recientes primero
        MvcResult todas = mockMvc.perform(getConAuth("/api/clientes/1/citas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThan(0))))
                .andExpect(jsonPath("$[*].clienteId", everyItem(is(1))))
                .andReturn();

        JsonNode listaTodas = objectMapper.readTree(todas.getResponse().getContentAsString());
        for (int i = 1; i < listaTodas.size(); i++) {
            LocalDateTime anterior = LocalDateTime.parse(listaTodas.get(i - 1).get("horaProgramada").asText());
            LocalDateTime actual = LocalDateTime.parse(listaTodas.get(i).get("horaProgramada").asText());
            assertFalse(anterior.isBefore(actual), "Las citas deben venir ordenadas de más reciente a más antigua");
        }

        // Filtradas por ?estado=ATENDIDA
        mockMvc.perform(getConAuth("/api/clientes/1/citas?estado=ATENDIDA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThan(0))))
                .andExpect(jsonPath("$[*].clienteId", everyItem(is(1))))
                .andExpect(jsonPath("$[*].estado", everyItem(is("ATENDIDA"))));

        // Próximas citas del cliente 1 (solo RESERVADA desde ahora)
        MvcResult proximas = mockMvc.perform(getConAuth("/api/clientes/1/citas/proximas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThan(0))))
                .andExpect(jsonPath("$[*].clienteId", everyItem(is(1))))
                .andExpect(jsonPath("$[*].estado", everyItem(is("RESERVADA"))))
                .andReturn();

        JsonNode listaProximas = objectMapper.readTree(proximas.getResponse().getContentAsString());
        LocalDateTime ahora = LocalDateTime.now().minusSeconds(5);
        for (JsonNode item : listaProximas) {
            LocalDateTime hora = LocalDateTime.parse(item.get("horaProgramada").asText());
            assertFalse(hora.isBefore(ahora), "Todas las citas próximas deben ser desde ahora en adelante");
        }
    }

    @Test
    void rutasDeCitasSinTokenDevuelven401() throws Exception {
        mockMvc.perform(get("/api/clientes/1/citas"))
                .andExpect(status().isUnauthorized());
    }

    private MockHttpServletRequestBuilder getConAuth(String url) {
        return get(url).header("Authorization", "Bearer " + tokenAna());
    }

    private MockHttpServletRequestBuilder postConAuth(String url) {
        return post(url).header("Authorization", "Bearer " + tokenAna());
    }

    private String tokenAna() {
        return jwtService.generar(
                "ana.quispe@correo.com",
                Map.of("usuarioId", 13L, "rol", "CLIENTE", "clienteId", 1L));
    }
}
