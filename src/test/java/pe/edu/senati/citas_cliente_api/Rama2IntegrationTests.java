package pe.edu.senati.citas_cliente_api;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("demo")
@Transactional
class Rama2IntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void catalogoServiciosDevuelve7ActivosOrdenadosPorTituloSinAcupuntura() throws Exception {
        mockMvc.perform(get("/api/catalogo/servicios"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(7)))
                .andExpect(jsonPath("$[0].titulo").value("Drenaje linfático"))
                .andExpect(jsonPath("$[1].titulo").value("Electroterapia"))
                .andExpect(jsonPath("$[2].titulo").value("Fisioterapia"))
                .andExpect(jsonPath("$[3].titulo").value("Masoterapia"))
                .andExpect(jsonPath("$[4].titulo").value("Psicoterapia"))
                .andExpect(jsonPath("$[5].titulo").value("Terapia de lenguaje"))
                .andExpect(jsonPath("$[6].titulo").value("Terapia ocupacional"))
                .andExpect(jsonPath("$[*].titulo", not(hasItem("Acupuntura"))));
    }

    @Test
    void terapistasDeServicio1DevuelveMariaYPedroSinDiego() throws Exception {
        mockMvc.perform(get("/api/catalogo/servicios/1/terapistas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].nombre").value("María Gutiérrez León"))
                .andExpect(jsonPath("$[1].id").value(4))
                .andExpect(jsonPath("$[1].nombre").value("Pedro Sánchez Cruz"));
    }

    @Test
    void terapistasDeServicioInexistenteDevuelve404() throws Exception {
        mockMvc.perform(get("/api/catalogo/servicios/999/terapistas"))
                .andExpect(status().isNotFound());
    }

    @Test
    void disponibilidadTerapista1UnDiaDeSemanaFuturoLibreDevuelve7Bloques() throws Exception {
        LocalDate miercolesFuturo = LocalDate.now()
                .plusWeeks(3)
                .with(TemporalAdjusters.nextOrSame(DayOfWeek.WEDNESDAY));

        mockMvc.perform(get("/api/disponibilidad")
                        .param("terapistaId", "1")
                        .param("servicioId", "1")
                        .param("fecha", miercolesFuturo.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.terapistaId").value(1))
                .andExpect(jsonPath("$.servicioId").value(1))
                .andExpect(jsonPath("$.fecha").value(miercolesFuturo.toString()))
                .andExpect(jsonPath("$.duracion").value(50))
                .andExpect(jsonPath("$.horasLibres", contains(
                        "08:00:00",
                        "08:50:00",
                        "09:40:00",
                        "10:30:00",
                        "11:20:00",
                        "12:10:00",
                        "13:00:00")));
    }

    @Test
    void disponibilidadTerapista1ConCitaReservadaQuitaBloqueOcupado() throws Exception {
        LocalDate fechaConCita29 = LocalDate.now().plusDays(3);
        if (fechaConCita29.getDayOfWeek() == DayOfWeek.SUNDAY) {
            fechaConCita29 = fechaConCita29.plusDays(1);
        }

        // En citas_db la cita 29 (terapista 1, servicio 1, 12:30:00 a 13:20:00) se cruza con 12:10:00 y 13:00:00
        mockMvc.perform(get("/api/disponibilidad")
                        .param("terapistaId", "1")
                        .param("servicioId", "1")
                        .param("fecha", fechaConCita29.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.horasLibres", not(hasItem("12:10:00"))))
                .andExpect(jsonPath("$.horasLibres", not(hasItem("13:00:00"))))
                .andExpect(jsonPath("$.horasLibres", hasItem("08:00:00")));
    }

    @Test
    void disponibilidadUnDomingoDevuelveListaVacia() throws Exception {
        LocalDate proximoDomingo = LocalDate.now()
                .with(TemporalAdjusters.next(DayOfWeek.SUNDAY));

        mockMvc.perform(get("/api/disponibilidad")
                        .param("terapistaId", "1")
                        .param("servicioId", "1")
                        .param("fecha", proximoDomingo.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.terapistaId").value(1))
                .andExpect(jsonPath("$.servicioId").value(1))
                .andExpect(jsonPath("$.fecha").value(proximoDomingo.toString()))
                .andExpect(jsonPath("$.duracion").value(50))
                .andExpect(jsonPath("$.horasLibres", empty()));
    }

    @Test
    void disponibilidadValidaciones400Y404() throws Exception {
        // Terapista 2 no atiende el servicio 1 -> 400
        mockMvc.perform(get("/api/disponibilidad")
                        .param("terapistaId", "2")
                        .param("servicioId", "1"))
                .andExpect(status().isBadRequest());

        // Terapista inexistente -> 404
        mockMvc.perform(get("/api/disponibilidad")
                        .param("terapistaId", "999")
                        .param("servicioId", "1"))
                .andExpect(status().isNotFound());

        // Servicio inexistente -> 404
        mockMvc.perform(get("/api/disponibilidad")
                        .param("terapistaId", "1")
                        .param("servicioId", "999"))
                .andExpect(status().isNotFound());
    }
}
