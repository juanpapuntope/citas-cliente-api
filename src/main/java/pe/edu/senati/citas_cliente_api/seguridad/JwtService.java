package pe.edu.senati.citas_cliente_api.seguridad;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtBuilder;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Map;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/** Crea y valida los tokens JWT (firmados con HMAC-SHA256 y una clave secreta). */
@Service
public class JwtService {

    private final SecretKey clave;
    private final long minutos;

    public JwtService(
            @Value("${app.jwt.secreto}") String secreto,
            @Value("${app.jwt.minutos}") long minutos) {
        // La clave debe tener al menos 32 caracteres (256 bits)
        this.clave = Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8));
        this.minutos = minutos;
    }

    /** Crea un token para "sujeto" (el correo) con los datos extra (claims) que se indiquen. */
    public String generar(String sujeto, Map<String, Object> datos) {
        Date ahora = new Date();
        JwtBuilder token = Jwts.builder()
                .subject(sujeto)
                .issuedAt(ahora)
                .expiration(new Date(ahora.getTime() + minutos * 60_000));
        datos.forEach(token::claim);
        return token.signWith(clave).compact();
    }

    /** Comprueba la firma y la fecha de vencimiento. Si algo falla lanza JwtException. */
    public Claims validar(String token) {
        return Jwts.parser().verifyWith(clave).build().parseSignedClaims(token).getPayload();
    }

    public long getMinutos() {
        return minutos;
    }
}
