package pe.edu.senati.citas_cliente_api.cita.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDateTime;

/** Datos de la cita actualizada tras cancelar, reprogramar o valorar. */
public record CitaCambioResponse(
        Long id,
        Long clienteId,
        Long terapistaId,
        Long servicioId,
        Long recepcionistaId,
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime horaProgramada,
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime horaInicio,
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime horaFin,
        String estado,
        Integer valoracion) {
}
