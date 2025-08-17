package com.bentalla.login_register.security.jwt;


// =====================================================
// 2. JWT AUTHENTICATION ENTRY POINT
// =====================================================


import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * Point d'entrée pour les erreurs d'authentification
 * Appelé quand un utilisateur non-authentifié tente d'accéder à une ressource protégée
 */
@Slf4j
@Component
public class JwtAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Méthode appelée automatiquement en cas d'erreur d'authentification
     * Retourne une réponse JSON au lieu de la page HTML par défaut
     */
    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException authException
    ) throws IOException, ServletException {

        // Log de l'erreur avec contexte
        log.error("Unauthorized error: {} - Path: {} - IP: {}",
                authException.getMessage(),
                request.getServletPath(),
                request.getRemoteAddr()
        );

        // Déterminer le message d'erreur approprié
        String errorMessage = determineErrorMessage(request, authException);

        // Construire la réponse JSON
        Map<String, Object> errorDetails = new HashMap<>();
        errorDetails.put("timestamp", LocalDateTime.now().toString());
        errorDetails.put("status", HttpStatus.UNAUTHORIZED.value());
        errorDetails.put("error", "Unauthorized");
        errorDetails.put("message", errorMessage);
        errorDetails.put("path", request.getServletPath());

        // Ajouter des détails supplémentaires en mode debug
        if (isDebugMode()) {
            errorDetails.put("exception", authException.getClass().getSimpleName());
            errorDetails.put("details", getDetailedError(request));
        }

        // Configuration de la réponse HTTP
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");

        // Headers de sécurité
        response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        response.setHeader("Pragma", "no-cache");
        response.setHeader("Expires", "0");

        // Écriture de la réponse JSON
        String jsonResponse = objectMapper.writeValueAsString(errorDetails);
        response.getWriter().write(jsonResponse);
    }

    /**
     * Détermine le message d'erreur approprié selon le contexte
     */
    private String determineErrorMessage(HttpServletRequest request, AuthenticationException exception) {
        String authHeader = request.getHeader("Authorization");

        if (authHeader == null || authHeader.isEmpty()) {
            return "Authorization header is missing. Please provide a valid JWT token.";
        }

        if (!authHeader.startsWith("Bearer ")) {
            return "Invalid authorization header format. Use: Bearer <token>";
        }

        // Vérifier si c'est une erreur spécifique
        String exceptionMessage = exception.getMessage();
        if (exceptionMessage != null) {
            if (exceptionMessage.contains("expired")) {
                return "JWT token has expired. Please refresh your token.";
            }
            if (exceptionMessage.contains("malformed")) {
                return "JWT token is malformed. Please provide a valid token.";
            }
            if (exceptionMessage.contains("blacklisted")) {
                return "JWT token has been revoked. Please login again.";
            }
        }

        return "Authentication failed. Please check your credentials and try again.";
    }

    /**
     * Informations détaillées pour le debugging
     */
    private Map<String, String> getDetailedError(HttpServletRequest request) {
        Map<String, String> details = new HashMap<>();

        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            // Masquer le token pour la sécurité
            String maskedToken = token.substring(0, Math.min(10, token.length())) + "...";
            details.put("token_preview", maskedToken);
        }

        details.put("method", request.getMethod());
        details.put("remote_address", request.getRemoteAddr());
        details.put("user_agent", request.getHeader("User-Agent"));

        return details;
    }

    /**
     * Vérifie si on est en mode debug (dev seulement)
     */
    private boolean isDebugMode() {
        String profile = System.getProperty("spring.profiles.active", "");
        return profile.contains("dev") || profile.contains("debug");
    }
}