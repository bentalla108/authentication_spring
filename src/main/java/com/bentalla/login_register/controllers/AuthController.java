package com.bentalla.login_register.controllers;

import com.bentalla.login_register.dto.*;
import com.bentalla.login_register.entity.CustomUserDetails;
import com.bentalla.login_register.entity.token.RefreshTokenEntity;
import com.bentalla.login_register.exception.UserLoginException;
import com.bentalla.login_register.security.jwt.JwtTokenService;
import com.bentalla.login_register.services.AuthService;
import com.bentalla.login_register.services.RefreshTokenService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Authorization Rest API",
        description = "Endpoints publics pour l'authentification et l'enregistrement")
public class AuthController {

    private final AuthService authService;
    private final RefreshTokenService refreshTokenService;
    private final JwtTokenService jwtTokenService;

    /**
     * Vérifie si un email est déjà utilisé
     */
    @Operation(summary = "Vérifie si l'email donné est déjà utilisé")
    @GetMapping("/check-email")
    public ResponseEntity<ApiResponseDto> checkEmailInUse(@RequestParam("email") String email) {
        log.debug("Vérification de l'email: {}", email);
        Boolean emailExists = authService.emailAlreadyExists(email);
        return ResponseEntity.ok(new ApiResponseDto(true, emailExists.toString()));
    }

    /**
     * Vérifie si un nom d'utilisateur est déjà utilisé
     */
    @Operation(summary = "Vérifie si le nom d'utilisateur donné est déjà utilisé")
    @GetMapping("/check-username")
    public ResponseEntity<ApiResponseDto> checkUsernameInUse(@RequestParam("username") String username) {
        log.debug("Vérification du username: {}", username);
        Boolean usernameExists = authService.usernameAlreadyExists(username);
        return ResponseEntity.ok(new ApiResponseDto(true, usernameExists.toString()));
    }

    /**
     * Point d'entrée pour la connexion utilisateur
     */
    @PostMapping("/login")
    @Operation(summary = "Connecte l'utilisateur et retourne les tokens d'authentification")
    public ResponseEntity<JwtTokenDto> authenticateUser(@Valid @RequestBody LoginDto loginRequest) {
        log.info("Tentative de connexion pour: {}", loginRequest.getEmail());

        // Authentifier l'utilisateur
        Authentication authentication = authService.authenticateUser(loginRequest)
                .orElseThrow(() -> new UserLoginException("Impossible de connecter l'utilisateur: " + loginRequest.getEmail()));

        // Récupérer les détails de l'utilisateur
        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        log.info("Utilisateur connecté avec succès: {}", userDetails.getUsername());

        // Mettre à jour le contexte de sécurité
        SecurityContextHolder.getContext().setAuthentication(authentication);

        // Générer les tokens
        String accessToken = authService.generateToken(userDetails);
        RefreshTokenEntity refreshToken = refreshTokenService.createRefreshToken(userDetails);

        // Construire la réponse
        JwtTokenDto response = JwtTokenDto.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken.getToken())
                .tokenType("Bearer")
                .expiresIn(jwtTokenService.getAccessTokenExpiration())
                .build();

        return ResponseEntity.ok(response);
    }

    /**
     * Point d'entrée pour l'enregistrement utilisateur
     */
    @PostMapping("/register")
    @Operation(summary = "Enregistre un nouvel utilisateur")
    public ResponseEntity<ApiResponseDto> registerUser(@Valid @RequestBody RegistrationDto registrationRequest) {
        log.info("Tentative d'enregistrement pour: {}", registrationRequest.getEmail());

        return authService.registerUser(registrationRequest)
                .map(user -> {
                    log.info("Utilisateur enregistré avec succès: {}", user.getUsername());

                    // TODO: Publier un événement pour l'envoi d'email de vérification
                    // applicationEventPublisher.publishEvent(new OnUserRegistrationCompleteEvent(user));

                    return ResponseEntity.status(HttpStatus.CREATED)
                            .body(new ApiResponseDto(true, "Utilisateur enregistré avec succès. Vérifiez votre email."));
                })
                .orElseThrow(() -> new RuntimeException("Erreur lors de l'enregistrement"));
    }

    /**
     * Rafraîchit le token JWT expiré
     */
    @PostMapping("/refresh")
    @Operation(summary = "Rafraîchit le token d'accès expiré")
    public ResponseEntity<JwtTokenDto> refreshToken(
            @Valid @RequestBody JwtTokenRefresh tokenRefreshRequest,
            @AuthenticationPrincipal CustomUserDetails currentUser) {

        log.info("Demande de rafraîchissement de token pour: {}",
                currentUser != null ? currentUser.getUsername() : "utilisateur non authentifié");

        // Si l'utilisateur n'est pas authentifié, essayer d'extraire l'info du refresh token
        if (currentUser == null) {
            String refreshTokenStr = tokenRefreshRequest.getRefreshToken();
            RefreshTokenEntity refreshToken = refreshTokenService.findByToken(refreshTokenStr)
                    .orElseThrow(() -> new UserLoginException("Refresh token invalide"));
            currentUser = new CustomUserDetails(refreshToken.getUser());
        }

        CustomUserDetails finalCurrentUser = currentUser;
        return authService.refreshJwtToken(tokenRefreshRequest, currentUser)
                .map(newAccessToken -> {
                    log.info("Nouveau token d'accès généré pour: {}", finalCurrentUser.getUsername());

                    JwtTokenDto response = JwtTokenDto.builder()
                            .accessToken(newAccessToken)
                            .refreshToken(tokenRefreshRequest.getRefreshToken())
                            .tokenType("Bearer")
                            .expiresIn(jwtTokenService.getAccessTokenExpiration())
                            .build();

                    return ResponseEntity.ok(response);
                })
                .orElseThrow(() -> new UserLoginException("Impossible de rafraîchir le token"));
    }

//    /**
//     * Déconnexion - Supprime le refresh token
//     */
//    @PostMapping("/logout")
//    @Operation(summary = "Déconnecte l'utilisateur en supprimant ses tokens")
//    public ResponseEntity<ApiResponseDto> logout(
//            @Valid @RequestBody LogoutRequest logoutRequest,
//            @AuthenticationPrincipal CustomUserDetails currentUser) {
//
//        log.info("Demande de déconnexion pour: {}", currentUser.getUsername());
//
//        // Supprimer le refresh token spécifique ou tous les tokens de l'utilisateur
//        if (logoutRequest.getRefreshToken() != null) {
//            refreshTokenService.findByToken(logoutRequest.getRefreshToken())
//                    .ifPresent(token -> {
//                        if (token.belongsTo(currentUser.getUser())) {
//                            refreshTokenService.deleteById(token.getId());
//                            log.info("Refresh token supprimé pour: {}", currentUser.getUsername());
//                        }
//                    });
//        } else if (logoutRequest.isLogoutFromAllDevices()) {
//            // Déconnexion de tous les appareils
//            refreshTokenService.deleteByUser(currentUser.getUser());
//            log.info("Tous les refresh tokens supprimés pour: {}", currentUser.getUsername());
//        }
//
//        // Vider le contexte de sécurité
//        SecurityContextHolder.clearContext();
//
//        return ResponseEntity.ok(new ApiResponseDto(true, "Déconnexion réussie"));
//    }

    /**
     * Endpoint de santé pour vérifier l'authentification
     */
//    @GetMapping("/me")
//    @Operation(summary = "Retourne les informations de l'utilisateur connecté")
//    public ResponseEntity<UserInfoResponse> getCurrentUser(@AuthenticationPrincipal CustomUserDetails currentUser) {
//        if (currentUser == null) {
//            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
//        }
//
//        UserInfoResponse response = UserInfoResponse.builder()
//                .id(currentUser.getId())
//                .username(currentUser.getUsername())
//                .email(currentUser.getUser().getEmail())
//                .roles(currentUser.getAuthorities().stream()
//                        .map(auth -> auth.getAuthority())
//                        .toList())
//                .build();
//
//        return ResponseEntity.ok(response);
//    }
}