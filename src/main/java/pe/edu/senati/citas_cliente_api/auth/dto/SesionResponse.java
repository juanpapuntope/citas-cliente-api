package pe.edu.senati.citas_cliente_api.auth.dto;

/** Respuesta del login: los datos de la sesión y el TOKEN que se envía en cada petición. */
public record SesionResponse(
        Long usuarioId,
        String email,
        String rol,
        Long clienteId,
        String nombre,
        String token,
        long expiraEnMinutos) {
}

