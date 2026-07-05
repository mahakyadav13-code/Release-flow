package com.miniarm.security;

import com.miniarm.config.JwtProperties;
import com.miniarm.model.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.UUID;

/**
 * Issues and validates HS256 JWTs using the configured secret. Two flavors:
 * <ul>
 *     <li><b>access</b> tokens — short-lived, carry role and organization id, used by every API call.</li>
 *     <li><b>refresh</b> tokens — long-lived, only carry the subject, exchanged for a fresh access token.</li>
 * </ul>
 */
@Slf4j
@Component
public class JwtUtil {

    public static final String CLAIM_ROLE = "role";
    public static final String CLAIM_ORG_ID = "orgId";
    public static final String CLAIM_TYPE = "tokenType";
    public static final String TYPE_ACCESS = "access";
    public static final String TYPE_REFRESH = "refresh";

    private final JwtProperties props;
    private final SecretKey signingKey;

    public JwtUtil(JwtProperties props) {
        this.props = props;
        if (props.secret() == null || props.secret().isBlank()) {
            throw new IllegalStateException("miniarm.jwt.secret must be configured");
        }
        // Secret expected to be base64-encoded for HS256/HS512 length safety.
        byte[] keyBytes;
        try {
            keyBytes = Decoders.BASE64.decode(props.secret());
        } catch (Exception ex) {
            // Covers IllegalArgumentException and DecodingException (Base64URL chars like '-')
            keyBytes = props.secret().getBytes();
        }
        // HS256 requires >= 256 bits (32 bytes). Pad if too short.
        if (keyBytes.length < 32) {
            log.warn("JWT secret is only {} bits — padding to 256 bits. "
                    + "Set a stronger JWT_SECRET (>= 32 bytes / 256 bits) for production.",
                    keyBytes.length * 8);
            byte[] padded = new byte[32];
            System.arraycopy(keyBytes, 0, padded, 0, keyBytes.length);
            keyBytes = padded;
        }
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
    }

    public String generateAccessToken(User user) {
        Date now = new Date();
        return Jwts.builder()
                .issuer(props.issuer())
                .subject(user.getId().toString())
                .issuedAt(now)
                .expiration(new Date(now.getTime() + props.accessTokenExpirationMs()))
                .claim(CLAIM_ROLE, user.getRole().name())
                .claim(CLAIM_ORG_ID, user.getOrganization().getId().toString())
                .claim(CLAIM_TYPE, TYPE_ACCESS)
                .claim("email", user.getEmail())
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();
    }

    public String generateRefreshToken(User user) {
        Date now = new Date();
        return Jwts.builder()
                .issuer(props.issuer())
                .subject(user.getId().toString())
                .issuedAt(now)
                .expiration(new Date(now.getTime() + props.refreshTokenExpirationMs()))
                .claim(CLAIM_TYPE, TYPE_REFRESH)
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();
    }

    /** @return parsed claims; throws {@link JwtException} for invalid/expired tokens. */
    public Claims parse(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .requireIssuer(props.issuer())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public boolean isValid(String token) {
        try {
            parse(token);
            return true;
        } catch (JwtException | IllegalArgumentException ex) {
            log.debug("JWT validation failed: {}", ex.getMessage());
            return false;
        }
    }

    public UUID extractUserId(String token) {
        return UUID.fromString(parse(token).getSubject());
    }

    public long getAccessTokenExpirationSeconds() {
        return props.accessTokenExpirationMs() / 1000;
    }
}
