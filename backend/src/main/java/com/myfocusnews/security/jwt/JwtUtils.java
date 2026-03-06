package com.myfocusnews.security.jwt;

import com.myfocusnews.security.services.UserDetailsImpl;
import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.security.Key;
import java.util.Date;

@Component
public class JwtUtils {
    private static final Logger logger = LoggerFactory.getLogger(JwtUtils.class);

    // Provide a default secret for dev if property is missing. 
    // In production, this must be in application.properties/env vars.
    @Value("${app.jwtSecret:mySuperSecretKeyForJwtSigningThatMustBeLongEnoughToSatisfyTheLibraryRequirements1234567890}")
    private String jwtSecret;

    @Value("${app.jwtExpirationMs:86400000}") // 24 hours
    private int jwtExpirationMs;

    public String generateJwtToken(Authentication authentication) {
        UserDetailsImpl userPrincipal = (UserDetailsImpl) authentication.getPrincipal();

        return Jwts.builder()
                .setSubject((userPrincipal.getUsername()))
                .setIssuedAt(new Date())
                .setExpiration(new Date((new Date()).getTime() + jwtExpirationMs))
                .signWith(key(), SignatureAlgorithm.HS256)
                .compact();
    }

    private Key key() {
        return Keys.hmacShaKeyFor(Decoders.BASE64.decode(convertToBase64(jwtSecret)));
    }
    
    // Helper to ensure secret is usable as base64 if it's plain text (for dev simplicity)
    private String convertToBase64(String secret) {
        // If the secret is already base64 encoded, this might double encode, 
        // but for this simple setup we assume the input needs to be bytes. 
        // We'll just use the bytes of the string directly if it's a simple string.
        // Actually, existing Keys.hmacShaKeyFor expects bytes. 
        // Let's just use .getBytes() for simplicity in this generated code 
        // and avoid the Base64 decoder if we just want a raw string key.
        // BUT strict JWT often prefers Base64. 
        // Let's stick to standard practice: The secret SHOULD be Base64.
        // For dev, I'll encode it here if I can't rely on it being encoded.
        return java.util.Base64.getEncoder().encodeToString(secret.getBytes());
    }

    public String getUserNameFromJwtToken(String token) {
        return Jwts.parserBuilder().setSigningKey(key()).build()
                .parseClaimsJws(token).getBody().getSubject();
    }

    public boolean validateJwtToken(String authToken) {
        try {
            Jwts.parserBuilder().setSigningKey(key()).build().parseClaimsJws(authToken);
            return true;
        } catch (MalformedJwtException e) {
            logger.error("Invalid JWT token: {}", e.getMessage());
        } catch (ExpiredJwtException e) {
            logger.error("JWT token is expired: {}", e.getMessage());
        } catch (UnsupportedJwtException e) {
            logger.error("JWT token is unsupported: {}", e.getMessage());
        } catch (IllegalArgumentException e) {
            logger.error("JWT claims string is empty: {}", e.getMessage());
        }

        return false;
    }
}
