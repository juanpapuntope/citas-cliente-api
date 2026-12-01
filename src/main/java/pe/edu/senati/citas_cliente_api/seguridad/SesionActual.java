package pe.edu.senati.citas_cliente_api.seguridad;

import io.jsonwebtoken.Claims;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

/** Datos del usuario que hizo la petición, tomados del token (nunca del body). */
public final class SesionActual {

    private SesionActual() {
    }

    private static Claims datos() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        if (a == null || !(a.getDetails() instanceof Claims datos)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "No hay una sesión válida");
        }
        return datos;
    }

    public static Long usuarioId() {
        return datos().get("usuarioId", Long.class);
    }

    public static String rol() {
        return datos().get("rol", String.class);
    }

    /** Un id guardado en el token, por ejemplo "terapistaId" o "clienteId". */
    public static Long id(String nombre) {
        return datos().get(nombre, Long.class);
    }

    /** OWASP API1: solo puedes usar TUS datos. Si el id de la ruta no es el tuyo -> 403. */
    public static void exigirPropio(String nombre, Long idDeLaRuta) {
        if (!idDeLaRuta.equals(id(nombre))) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Solo puedes ver o cambiar tus propios datos");
        }
    }
}
