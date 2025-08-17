package com.bentalla.login_register.services;

import com.bentalla.login_register.entity.CustomUserDetails;
import com.bentalla.login_register.entity.UserEntity;
import com.bentalla.login_register.entity.token.RefreshTokenEntity;
import com.bentalla.login_register.event.UserDeletionEvent;
import com.bentalla.login_register.exception.JwtTokenException;
import com.bentalla.login_register.repository.RefreshTokenRepository;
import com.bentalla.login_register.security.jwt.JwtTokenService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtTokenService jwtTokenService;
    private final UserService userService;

    @Value("${app.jwt.refresh-token-expiration:604800000}") // 7 jours
    private long refreshTokenDurationMs;

    @Value("${app.jwt.max-refresh-tokens-per-user:5}") // Max 5 tokens par user
    private int maxTokensPerUser;

    /**
     * Find a refresh token based on the token itself
     */
    public Optional<RefreshTokenEntity> findByToken(String token) {
        log.debug("Recherche du refresh token");
        return refreshTokenRepository.findByToken(token);
    }

    /**
     * Find all refresh tokens for a user
     */
    public List<RefreshTokenEntity> findByUser(UserEntity user) {
        return refreshTokenRepository.findByUser(user);
    }

    /**
     * Creates and returns a new refresh token
     */
    @Transactional
    public RefreshTokenEntity createRefreshToken(CustomUserDetails customUserDetails) {
        log.info("Création d'un nouveau refresh token pour l'utilisateur: {}",
                customUserDetails.getUsername());

        // Récupérer l'utilisateur complet
        UserEntity user = userService.getUserById(customUserDetails.getId());

        // Nettoyer les anciens tokens expirés
        int deletedTokens = deleteExpiredTokensByUser(user);
        if (deletedTokens > 0) {
            log.debug("Suppression de {} tokens expirés pour l'utilisateur {}",
                    deletedTokens, user.getUsername());
        }

        // Vérifier la limite de tokens par utilisateur
        enforceTokenLimit(user);

        // Créer le nouveau refresh token
        RefreshTokenEntity refreshToken = new RefreshTokenEntity();
        refreshToken.setUser(user); // ✅ Maintenant possible
        refreshToken.setToken(generateUniqueToken(customUserDetails));
        refreshToken.setExpiryDate(Instant.now().plusMillis(refreshTokenDurationMs));
        refreshToken.setRefreshCount(0L);

        return refreshTokenRepository.save(refreshToken);
    }

    /**
     * Enforce token limit per user
     */
    private void enforceTokenLimit(UserEntity user) {
        List<RefreshTokenEntity> userTokens = refreshTokenRepository.findByUser(user);

        if (userTokens.size() >= maxTokensPerUser) {
            log.warn("Limite de tokens atteinte pour l'utilisateur {}. Suppression du plus ancien.",
                    user.getUsername());

            // Supprimer le token le plus ancien
            RefreshTokenEntity oldestToken = userTokens.stream()
                    .min((t1, t2) -> {
                        Instant date1 = t1.getLastUsedDate() != null ? t1.getLastUsedDate() : t1.getCreatedAt();
                        Instant date2 = t2.getLastUsedDate() != null ? t2.getLastUsedDate() : t2.getCreatedAt();
                        return date1.compareTo(date2);
                    })
                    .orElse(userTokens.get(0));

            refreshTokenRepository.delete(oldestToken);
        }
    }

    /**
     * Generate a unique token
     */
    private String generateUniqueToken(CustomUserDetails customUserDetails) {
        String token;
        int attempts = 0;
        final int MAX_ATTEMPTS = 5;

        do {
            token = jwtTokenService.generateRefreshToken(
                    customUserDetails, customUserDetails.getId()
            );
            attempts++;

            if (attempts >= MAX_ATTEMPTS) {
                token = token + "." + UUID.randomUUID().toString();
                break;
            }
        } while (refreshTokenRepository.existsByToken(token));

        return token;
    }

    /**
     * Verify whether the token has expired and is valid
     */
    @Transactional
    public RefreshTokenEntity verifyExpiration(RefreshTokenEntity token) {
        log.debug("Vérification de l'expiration du refresh token");

        // Vérifier l'expiration stockée en base
        if (token.isExpired()) {
            log.warn("Refresh token expiré pour l'utilisateur: {}",
                    token.getUser().getUsername()); // ✅ Maintenant possible
            refreshTokenRepository.delete(token);
            throw new JwtTokenException(token.getToken(),
                    "Refresh token expiré. Veuillez vous reconnecter.");
        }

        // Vérifier aussi la validité JWT
        CustomUserDetails userDetails = new CustomUserDetails(token.getUser());
        if (!jwtTokenService.isTokenValid(token.getToken(), userDetails)) {
            log.warn("JWT refresh token invalide pour l'utilisateur: {}",
                    token.getUser().getUsername());
            throw new JwtTokenException(token.getToken(),
                    "Refresh token invalide. Veuillez vous reconnecter.");
        }

        return token;
    }

    /**
     * Alternative method for string token verification
     */
    public void verifyExpiration(String token, CustomUserDetails customUserDetails) {
        RefreshTokenEntity refreshToken = findByToken(token)
                .orElseThrow(() -> new JwtTokenException(token,
                        "Refresh token introuvable dans la base de données."));

        // Vérifier que le token appartient bien à l'utilisateur
        if (!refreshToken.belongsTo(userService.getUserById(customUserDetails.getId()))) {
            throw new JwtTokenException(token, "Token n'appartient pas à cet utilisateur");
        }

        verifyExpiration(refreshToken);
    }

    /**
     * Delete refresh token by ID
     */
    @Transactional
    public void deleteById(Long id) {
        log.info("Suppression du refresh token avec l'ID: {}", id);
        refreshTokenRepository.deleteById(id);
    }

    /**
     * Delete all refresh tokens for a user (logout from all devices)
     */
    @Transactional
    public void deleteByUser(UserEntity user) {
        log.info("Suppression de tous les refresh tokens pour l'utilisateur: {}",
                user.getUsername());
        refreshTokenRepository.deleteByUser(user);
    }

    /**
     * Delete expired tokens for a user
     */
    @Transactional
    public int deleteExpiredTokensByUser(UserEntity user) {
        log.debug("Nettoyage des tokens expirés pour l'utilisateur: {}",
                user.getUsername());
        return refreshTokenRepository.deleteByUserAndExpiryDateBefore(
                user, Instant.now()
        );
    }

    /**
     * Delete all expired tokens (scheduled task)
     */
    @Transactional
    public int deleteAllExpiredTokens() {
        log.info("Nettoyage global des refresh tokens expirés");
        return refreshTokenRepository.deleteByExpiryDateBefore(Instant.now());
    }

    /**
     * Increase the count of token usage
     */
    @Transactional
    public void increaseCount(RefreshTokenEntity refreshToken) {
        log.debug("Incrémentation du compteur d'utilisation pour le token");
        refreshToken.incrementRefreshCount();
        refreshTokenRepository.save(refreshToken);
    }

    /**
     * Check if a user has valid refresh tokens
     */
    public boolean hasValidRefreshToken(UserEntity user) {
        return refreshTokenRepository.existsByUserAndExpiryDateAfter(
                user, Instant.now()
        );
    }

    @EventListener
    @Transactional
    public void handleUserDeletion(UserDeletionEvent event) {
        log.info("Handling user deletion event for user: {}", event.getUsername());
        // You'll need to modify deleteByUser to work with userId
        refreshTokenRepository.deleteByUserId(event.getUserId());
    }
}