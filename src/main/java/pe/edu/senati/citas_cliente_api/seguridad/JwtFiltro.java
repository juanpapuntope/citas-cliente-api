package pe.edu.senati.citas_cliente_api.seguridad;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Se ejecuta en CADA petición, antes de llegar al controlador.
 * Si trae "Authorization: Bearer <token>" y el token es válido, deja al usuario autenticado
 * con su rol (ROLE_GERENTE, ROLE_CLIENTE...). Si no, la petición sigue sin usuario y
 * Spring Security responderá 401 en las rutas protegidas.
 */
@Component
public class JwtFiltro extends OncePerRequestFilter {

    private final JwtService jwt;

    public JwtFiltro(JwtService jwt) {
        this.jwt = jwt;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain chain)
            throws ServletException, IOException {
        String cabecera = request.getHeader("Authorization");
        if (cabecera != null && cabecera.startsWith("Bearer ")) {
            try {
                Claims datos = jwt.validar(cabecera.substring(7));
                String rol = datos.get("rol", String.class);
                var autenticacion = new UsernamePasswordAuthenticationToken(
                        datos.getSubject(),
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_" + rol)));
                autenticacion.setDetails(datos); // guardamos los claims para SesionActual
                SecurityContextHolder.getContext().setAuthentication(autenticacion);
            } catch (JwtException e) {
                // token alterado o vencido: no se autentica (las rutas protegidas darán 401)
            }
        }
        chain.doFilter(request, response);
    }
}
