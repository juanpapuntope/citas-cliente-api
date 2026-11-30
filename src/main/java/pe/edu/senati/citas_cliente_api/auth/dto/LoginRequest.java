package pe.edu.senati.citas_cliente_api.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/** Datos enviados para iniciar sesión como cliente. */
public record LoginRequest(
        @NotBlank(message = "El correo es obligatorio")
        @Email(message = "Correo no válido")
        String email,

        @NotBlank(message = "La contraseña es obligatoria")
        String password) {
}
