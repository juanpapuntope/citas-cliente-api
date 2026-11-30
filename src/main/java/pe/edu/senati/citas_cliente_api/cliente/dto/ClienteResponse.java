package pe.edu.senati.citas_cliente_api.cliente.dto;

import java.time.LocalDate;

/** Datos del perfil de un cliente. */
public record ClienteResponse(
        Long id,
        Long usuarioId,
        String nombres,
        String apellidos,
        String dni,
        LocalDate fechaNacimiento,
        String telefono,
        String correo) {
}
