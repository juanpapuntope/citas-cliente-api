package pe.edu.senati.citas_cliente_api.cita.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** Solicitud para valorar una cita atendida del 1 al 5. */
public record ValorarCitaRequest(
        @NotNull(message = "El clienteId es obligatorio")
        @Positive(message = "El clienteId debe ser positivo")
        Long clienteId,
        @NotNull(message = "La valoracion es obligatoria")
        @Min(value = 1, message = "La valoracion debe estar entre 1 y 5")
        @Max(value = 5, message = "La valoracion debe estar entre 1 y 5")
        Integer valoracion) {
}
