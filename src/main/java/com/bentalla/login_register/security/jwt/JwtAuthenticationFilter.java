package com.bentalla.login_register.security.jwt;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Filtre JWT qui s'exécute UNE FOIS par requête
 * Rôle : Intercepter TOUTES les requêtes et vérifier le JWT
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenService jwtTokenService;
    private final UserDetailsService userDetailsService;
//    private final TokenBlacklistService blacklistService; // Optionnel

    private static final String AUTHORIZATION_HEADER = "Authorization";
    private static final String BEARER_PREFIX = "Bearer ";

    /**
     * Méthode principale qui filtre chaque requête
     * Appelée automatiquement par Spring Security
     */
    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {

        try {
            // 1️⃣ EXTRACTION du token depuis le header
            String jwt = extractTokenFromRequest(request);

            // Si pas de token, on laisse passer (endpoints publics)
            if (jwt == null) {
                filterChain.doFilter(request, response);
                return;
            }

//            // 2️⃣ VÉRIFICATION de la blacklist (si activée)
//            if (blacklistService != null && blacklistService.isTokenBlacklisted(jwt)) {
//                log.warn("Blacklisted token used from IP: {}", request.getRemoteAddr());
//                // On ne set pas d'authentification = accès refusé
//                filterChain.doFilter(request, response);
//                return;
//            }

            // 3️⃣ EXTRACTION du username depuis le token
            String username = jwtTokenService.extractUsername(jwt);

            // 4️⃣ VÉRIFICATION : pas déjà authentifié
            if (username != null && SecurityContextHolder.getContext().getAuthentication() == null) {

                // 5️⃣ CHARGEMENT de l'utilisateur depuis la DB
                UserDetails userDetails = userDetailsService.loadUserByUsername(username);

                // 6️⃣ VALIDATION complète du token
                if (jwtTokenService.isTokenValid(jwt, userDetails)) {

                    // 7️⃣ CRÉATION du token d'authentification Spring Security
                    UsernamePasswordAuthenticationToken authToken =
                            new UsernamePasswordAuthenticationToken(
                                    userDetails,                    // Principal
                                    null,                           // Credentials (null car déjà authentifié)
                                    userDetails.getAuthorities()   // Authorities/Roles
                            );

                    // 8️⃣ AJOUT des détails de la requête
                    authToken.setDetails(
                            new WebAuthenticationDetailsSource().buildDetails(request)
                    );

                    // 9️⃣ MISE À JOUR du contexte de sécurité
                    SecurityContextHolder.getContext().setAuthentication(authToken);

                    log.debug("User {} authenticated successfully", username);
                } else {
                    log.warn("Invalid token for user: {}", username);
                }
            }

        } catch (Exception e) {
            // Log l'erreur mais ne bloque pas la requête
            log.error("Cannot set user authentication: {}", e.getMessage());
        }

        // 🔟 CONTINUATION de la chaîne de filtres
        filterChain.doFilter(request, response);
    }

    /**
     * Extrait le token JWT du header Authorization
     * Format attendu : "Bearer eyJhbGciOiJIUzUxMiJ9..."
     */
    private String extractTokenFromRequest(HttpServletRequest request) {
        String bearerToken = request.getHeader(AUTHORIZATION_HEADER);

        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith(BEARER_PREFIX)) {
            return bearerToken.substring(7); // Retire "Bearer "
        }

        // Alternative : chercher dans les cookies
        return extractTokenFromCookie(request);
    }

    /**
     * Alternative : extraction depuis un cookie (optionnel)
     */
    private String extractTokenFromCookie(HttpServletRequest request) {
        if (request.getCookies() != null) {
            for (var cookie : request.getCookies()) {
                if ("JWT-TOKEN".equals(cookie.getName())) {
                    return cookie.getValue();
                }
            }
        }
        return null;
    }

    /**
     * Détermine si ce filtre doit être ignoré pour certains paths
     * Optimisation pour les ressources statiques
     */
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getServletPath();

        // Skip le filtre pour les ressources statiques (performance)
        return path.startsWith("/static/") ||
                path.startsWith("/public/") ||
                path.endsWith(".css") ||
                path.endsWith(".js") ||
                path.endsWith(".html") ||
                path.endsWith(".png") ||
                path.endsWith(".jpg");
    }
}