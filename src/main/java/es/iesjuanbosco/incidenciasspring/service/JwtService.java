package es.iesjuanbosco.incidenciasspring.service;

import es.iesjuanbosco.incidenciasspring.entity.Usuario;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;

@Getter
@Service
public class JwtService {
    public static final String EMISOR = "IncidenciasSpring";

    private final SecretKey secretKey;

    public JwtService(@Value("${app.jwt.secret}") String claveBase64) {
        this.secretKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(claveBase64));
    }

    // Genera un token JWT para un usuario autenticado
    public String generateToken(Authentication authentication) {
        Usuario usuario = (Usuario) authentication.getPrincipal();
        // Filtramos por ROLE_ porque Spring Security también añade "FACTOR_PASSWORD" al hacer login
        List<String> roles = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(authority -> authority.startsWith("ROLE_"))
                .toList();

        Instant ahora = Instant.now();
        return Jwts.builder()
                .subject(usuario.getId())
                .issuer(EMISOR)
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plus(Duration.ofHours(24))))
                .claim("roles", roles)
                .claim("appVersion", "1")
                .signWith(secretKey, Jwts.SIG.HS256)
                .compact();
    }

}
