

package com.bentalla.login_register.security.jwt;

import com.bentalla.login_register.exception.JwtTokenException;
import io.jsonwebtoken.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Validateur JWT séparé pour une meilleure organisation
 * Inspiré de l'approche Accolite
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtTokenValidator {

    private final JwtTokenService tokenService;
//    private final TokenBlacklistService blacklistService; // Pour gérer les tokens révoqués

    /**
     * Valide complètement un token
     */
    public boolean validateToken(String token) {
        try {
            // Vérifie la signature et l'expiration
            tokenService.extractAllClaims(token);

            // Vérifie si le token n'est pas blacklisté
//            if (blacklistService.isBlacklisted(token)) {
//                throw new JwtTokenException("Token has been revoked");
//            }

            return true;

        } catch (SignatureException ex) {
            log.error("Invalid JWT signature: {}", ex.getMessage());
            throw new JwtTokenException("Invalid JWT signature");

        } catch (MalformedJwtException ex) {
            log.error("Invalid JWT token: {}", ex.getMessage());
            throw new JwtTokenException("Malformed JWT token");

        } catch (ExpiredJwtException ex) {
            log.error("JWT token is expired: {}", ex.getMessage());
            throw new JwtTokenException("JWT token expired");

        } catch (UnsupportedJwtException ex) {
            log.error("JWT token is unsupported: {}", ex.getMessage());
            throw new JwtTokenException("Unsupported JWT token");

        } catch (IllegalArgumentException ex) {
            log.error("JWT claims string is empty: {}", ex.getMessage());
            throw new JwtTokenException("JWT claims string is empty");
        }
    }
}