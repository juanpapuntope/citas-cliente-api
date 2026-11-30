package pe.edu.senati.citas_cliente_api.cita.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.LocalDateTime;

/** Solicitud para reprogramar una cita reservada a una nueva fecha y hora. */
public record ReprogramarCitaRequest(
        @NotNull(message = "El clienteId es obligatorio")
        @Positive(message = "El clienteId debe ser positivo")
        Long clienteId,
        @NotNull(message = "La horaProgramada es obligatoria")
        LocalDateTime horaProgramada) {
}
