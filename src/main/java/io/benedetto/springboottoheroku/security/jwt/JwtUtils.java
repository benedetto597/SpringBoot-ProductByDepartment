package io.benedetto.springboottoheroku.security.jwt;

import io.benedetto.springboottoheroku.config.DemoProperties;
import io.benedetto.springboottoheroku.security.UserDetailImpl;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.UnsupportedJwtException;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SecurityException;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import javax.annotation.PostConstruct;
import javax.crypto.SecretKey;
import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;
import org.springframework.web.util.WebUtils;

@Component
public class JwtUtils {
    private static final Logger logger = LoggerFactory.getLogger(JwtUtils.class);
    private static final int MIN_SECRET_BYTES = 64;

    @Value("${benedetto.app.jwtSecret:}")
    private String jwtSecret;

    @Value("${benedetto.app.jwtExpirationMs:86400000}")
    private long jwtExpirationMs;

    @Value("${benedetto.app.jwtCookieName:benedetto}")
    private String jwtCookie;

    private final DemoProperties demoProperties;
    private SecretKey signingKey;

    public JwtUtils(DemoProperties demoProperties) {
        this.demoProperties = demoProperties;
    }

    @PostConstruct
    public void init() {
        byte[] keyBytes = jwtSecret == null ? new byte[0] : jwtSecret.trim().getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < MIN_SECRET_BYTES) {
            this.signingKey = Keys.secretKeyFor(SignatureAlgorithm.HS512);
            logger.warn("JWT_SECRET is missing or shorter than 64 bytes; generated a random ephemeral HS512 key for this startup.");
        } else {
            this.signingKey = Keys.hmacShaKeyFor(keyBytes);
        }
    }

    public String getJwtFromCookies(HttpServletRequest request) {
        Cookie cookie = WebUtils.getCookie(request, jwtCookie);
        return cookie != null ? cookie.getValue() : null;
    }

    public ResponseCookie generateJwtCookie(UserDetailImpl userPrincipal) {
        String jwt = generateTokenFromUsername(userPrincipal.getUsername());
        return ResponseCookie.from(jwtCookie, jwt)
            .path("/")
            .maxAge(jwtExpirationMs / 1000L)
            .httpOnly(true)
            .secure(demoProperties.isCookieSecure())
            .sameSite("Strict")
            .build();
    }

    public ResponseCookie getCleanJwtCookie() {
        return ResponseCookie.from(jwtCookie, "")
            .path("/")
            .maxAge(0)
            .httpOnly(true)
            .secure(demoProperties.isCookieSecure())
            .sameSite("Strict")
            .build();
    }

    public String getUserNameFromJwtToken(String token) {
        return Jwts.parserBuilder()
            .setSigningKey(signingKey)
            .build()
            .parseClaimsJws(token)
            .getBody()
            .getSubject();
    }

    public boolean validateJwtToken(String authToken) {
        try {
            Jwts.parserBuilder().setSigningKey(signingKey).build().parseClaimsJws(authToken);
            return true;
        } catch (SecurityException e) {
            logger.debug("Invalid JWT signature");
        } catch (MalformedJwtException e) {
            logger.debug("Invalid JWT token");
        } catch (ExpiredJwtException e) {
            logger.debug("JWT token is expired");
        } catch (UnsupportedJwtException e) {
            logger.debug("JWT token is unsupported");
        } catch (IllegalArgumentException e) {
            logger.debug("JWT claims string is empty");
        }
        return false;
    }

    public String generateTokenFromUsername(String username) {
        Date now = new Date();
        return Jwts.builder()
            .setSubject(username)
            .setIssuedAt(now)
            .setExpiration(new Date(now.getTime() + jwtExpirationMs))
            .signWith(signingKey, SignatureAlgorithm.HS512)
            .compact();
    }
}
