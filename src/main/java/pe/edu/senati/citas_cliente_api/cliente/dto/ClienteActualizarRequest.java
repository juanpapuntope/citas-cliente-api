package pe.edu.senati.citas_cliente_api.cliente.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Datos editables del perfil de un cliente. */
public record ClienteActualizarRequest(
        @NotBlank(message = "Los nombres son obligatorios")
        @Size(max = 60, message = "Los nombres no pueden superar 60 caracteres")
        String nombres,

        @NotBlank(message = "Los apellidos son obligatorios")
        @Size(max = 60, message = "Los apellidos no pueden superar 60 caracteres")
        String apellidos,

        @Size(max = 15, message = "El teléfono no puede superar 15 caracteres")
        @Pattern(regexp = "^$|\\d{7,15}", message = "El teléfono debe tener entre 7 y 15 dígitos")
        String telefono,

        @NotBlank(message = "El correo es obligatorio")
        @Email(message = "Correo no válido")
        @Size(max = 100, message = "El correo no puede superar 100 caracteres")
        String correo) {
}
