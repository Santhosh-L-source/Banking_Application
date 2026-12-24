package net.javaguides.banking_app.security;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import javax.crypto.SecretKey;
import java.util.Date;
@Component
public class JwtUtil
{
    @Value("${jwt.secret}")
    private String secretKey;
    @Value("${jwt.expiration}")
    private long expirationMs;
    private SecretKey getSigningKey()
    {
        return Keys.hmacShaKeyFor(secretKey.getBytes());
    }
    // Generate a token containing the user's email as the subject
    public String generateToken(String emailId)
    {
        return generateToken(emailId, null);
    }

    // Generate a token containing the user's email and optional userId claim
    public String generateToken(String emailId, Long userId)
    {
        return generateToken(emailId, userId, "CLIENT");
    }

    public String generateToken(String emailId, Long userId, String role)
    {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + expirationMs);

        var builder = Jwts.builder()
                .subject(emailId)
                .issuedAt(now)
                .expiration(expiry);

        if (userId != null) {
            builder.claim("userId", userId);
        }
        builder.claim("role", role == null ? "CLIENT" : role.toUpperCase(java.util.Locale.ROOT));

        return builder.signWith(getSigningKey(), Jwts.SIG.HS256).compact();
    }

    // Parse the token and return all claims inside it
    private Claims extractAllClaims(String token)
    {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    // Extract the email (subject) from a token
    public String extractEmail(String token)
    {
        Claims claims = extractAllClaims(token);
        return claims.getSubject();
    }

    // Extract expiration date from a token
    public Date extractExpiration(String token)
    {
        Claims claims = extractAllClaims(token);
        return claims.getExpiration();
    }

    // Check if token is expired
    public boolean isTokenExpired(String token)
    {
        Date expirationDate = extractExpiration(token);
        Date currentDate = new Date();
        return expirationDate.before(currentDate);
    }

    // Validate token against a given email (and check expiry)
    public boolean validateToken(String token, String emailId)
    {
        String extractedEmail = extractEmail(token);

        if (!extractedEmail.equals(emailId)) {
            return false;
        }

        if (isTokenExpired(token)) {
            return false;
        }

        return true;
    }
}
