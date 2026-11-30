package pe.edu.senati.citas_cliente_api.cita.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

/** Datos de entrada para reservar una nueva cita. */
public record CitaCrearRequest(
        @NotNull(message = "El ID del cliente es obligatorio")
        Long clienteId,

        @NotNull(message = "El ID del terapista es obligatorio")
        Long terapistaId,

        @NotNull(message = "El ID del servicio es obligatorio")
        Long servicioId,

        @NotNull(message = "La hora programada es obligatoria")
        @Future(message = "La cita debe programarse en una fecha y hora futura")
        LocalDateTime horaProgramada
) {
}