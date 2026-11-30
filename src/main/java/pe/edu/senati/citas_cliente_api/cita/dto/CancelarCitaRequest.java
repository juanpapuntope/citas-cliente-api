package pe.edu.senati.citas_cliente_api.cita.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** Solicitud para cancelar una cita reservada. */
public record CancelarCitaRequest(
        @NotNull(message = "El clienteId es obligatorio")
        @Positive(message = "El clienteId debe ser positivo")
        Long clienteId) {
}
