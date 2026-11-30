package pe.edu.senati.citas_cliente_api.catalogo.dto;

import java.time.LocalDate;
import java.util.List;

/** Horas libres de una terapista para un servicio en una fecha determinada. */
public record DisponibilidadResponse(
        Long terapistaId,
        Long servicioId,
        LocalDate fecha,
        Integer duracion,
        List<String> horasLibres) {
}
