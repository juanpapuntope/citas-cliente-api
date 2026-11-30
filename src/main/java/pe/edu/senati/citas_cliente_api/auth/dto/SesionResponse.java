package pe.edu.senati.citas_cliente_api.auth.dto;

/** Datos de sesión devueltos al iniciar sesión o registrarse. */
public record SesionResponse(
        Long usuarioId,
        String email,
        String rol,
        Long clienteId,
        String nombre) {
}
