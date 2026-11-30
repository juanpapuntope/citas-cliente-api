package pe.edu.senati.citas_cliente_api.cita.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Datos de salida con el detalle completo de una cita. */
public record CitaResponse(
        Long id,
        Long clienteId,
        String clienteNombre,
        Long terapistaId,
        String terapistaNombre,
        Long servicioId,
        String servicioTitulo,
        BigDecimal servicioCosto,
        Integer servicioDuracion,
        LocalDateTime horaProgramada,
        LocalDateTime horaInicio,
        LocalDateTime horaFin,
        String estado,
        Integer valoracion
) {
}