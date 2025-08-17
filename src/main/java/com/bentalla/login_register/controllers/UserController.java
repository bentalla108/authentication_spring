package com.bentalla.login_register.controllers;

import com.bentalla.login_register.dto.*;
import com.bentalla.login_register.entity.CustomUserDetails;
import com.bentalla.login_register.entity.UserEntity;
import com.bentalla.login_register.exception.UpdatePasswordException;
import com.bentalla.login_register.services.AuthService;
import com.bentalla.login_register.services.RefreshTokenService;
import com.bentalla.login_register.services.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
@Tag(name = "User Rest API",
        description = "Endpoints sécurisés pour les utilisateurs connectés")
public class UserController {

    private final AuthService authService;
    private final UserService userService;
    private final RefreshTokenService refreshTokenService;
    private final PasswordEncoder passwordEncoder;

    /**
     * Récupère le profil de l'utilisateur connecté
     */
    @GetMapping("/me")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "Retourne le profil de l'utilisateur connecté")
    public ResponseEntity<UserProfileResponseDto> getUserProfile(
            @AuthenticationPrincipal CustomUserDetails currentUser) {

        log.info("Récupération du profil pour: {}", currentUser.getUsername());

        UserEntity user = userService.getUserById(currentUser.getId());

        UserProfileResponseDto profile = UserProfileResponseDto.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .emailVerified(user.getEmailVerified())
                .active(user.getActive())
                .roles(currentUser.getAuthorities().stream()
                        .map(auth -> auth.getAuthority())
                        .collect(Collectors.toList()))
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .build();

        return ResponseEntity.ok(profile);
    }

    /**
     * Met à jour le profil de l'utilisateur
     */
    @PutMapping("/profile")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "Met à jour le profil de l'utilisateur")
    public ResponseEntity<ApiResponseDto> updateUserProfile(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @Valid @RequestBody UpdateProfileRequestDto updateRequest) {

        log.info("Mise à jour du profil pour: {}", currentUser.getUsername());

        UserEntity user = userService.getUserById(currentUser.getId());

        // Mettre à jour les champs modifiables
        if (updateRequest.getUsername() != null && !updateRequest.getUsername().isBlank()) {
            // Vérifier l'unicité du nouveau username
            if (!user.getUsername().equals(updateRequest.getUsername()) &&
                    userService.existsByUsername(updateRequest.getUsername())) {
                return ResponseEntity.badRequest()
                        .body(new ApiResponseDto(false, "Ce nom d'utilisateur est déjà pris"));
            }
            user.setUsername(updateRequest.getUsername());
        }

        // Sauvegarder les modifications
        userService.save(user);

        return ResponseEntity.ok(new ApiResponseDto(true, "Profil mis à jour avec succès"));
    }

    /**
     * Retourne la liste des administrateurs (accès admin requis)
     */
//    @GetMapping("/admins")
//    @PreAuthorize("hasRole('ADMIN')")
//    @Operation(summary = "Retourne la liste des administrateurs. Nécessite un accès ADMIN")
//    public ResponseEntity<List<UserSummaryDto>> getAllAdmins() {
//        log.info("Récupération de la liste des administrateurs");
//
//        List<UserEntity> admins = userService.findAllAdmins();
//
//        List<UserSummaryDto> adminSummaries = admins.stream()
//                .map(admin -> UserSummaryDto.builder()
//                        .id(admin.getId())
//                        .username(admin.getUsername())
//                        .email(admin.getEmail())
//                        .active(admin.getActive())
//                        .build())
//                .collect(Collectors.toList());
//
//        return ResponseEntity.ok(adminSummaries);
//    }

    /**
     * Met à jour le mot de passe de l'utilisateur connecté
     */
    @PostMapping("/password/update")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "Permet à l'utilisateur de changer son mot de passe")
    public ResponseEntity<ApiResponseDto> updateUserPassword(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @Parameter(description = "Payload de changement de mot de passe")
            @Valid @RequestBody UpdatePasswordDto updatePasswordRequest) {

        log.info("Demande de changement de mot de passe pour: {}", currentUser.getUsername());

        // Récupérer l'utilisateur
        UserEntity user = userService.getUserById(currentUser.getId());

        // Vérifier l'ancien mot de passe
        if (!passwordEncoder.matches(updatePasswordRequest.getCurrentPassword(), user.getPassword())) {
            log.warn("Mot de passe actuel incorrect pour: {}", currentUser.getUsername());
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ApiResponseDto(false, "Mot de passe actuel incorrect"));
        }

        // Vérifier que le nouveau mot de passe est différent
        if (passwordEncoder.matches(updatePasswordRequest.getNewPassword(), user.getPassword())) {
            return ResponseEntity.badRequest()
                    .body(new ApiResponseDto(false, "Le nouveau mot de passe doit être différent de l'ancien"));
        }

        // Mettre à jour le mot de passe
        userService.updatePassword(user.getId(), updatePasswordRequest.getNewPassword());

        // Optionnel : Révoquer tous les refresh tokens pour forcer la reconnexion
        if (updatePasswordRequest.isLogoutAllDevices()) {
            refreshTokenService.deleteByUser(user);
            log.info("Tous les refresh tokens révoqués après changement de mot de passe pour: {}",
                    currentUser.getUsername());
        }

        // TODO: Publier un événement pour notification par email
        // applicationEventPublisher.publishEvent(new OnPasswordChangeEvent(user));

        return ResponseEntity.ok(new ApiResponseDto(true, "Mot de passe modifié avec succès"));
    }

//    /**
//     * Déconnecte l'utilisateur
//     */
//    @PostMapping("/logout")
//    @Operation(summary = "Déconnecte l'utilisateur et révoque ses tokens")
//    public ResponseEntity<ApiResponseDto> logoutUser(
//            @AuthenticationPrincipal CustomUserDetails currentUser,
//            @Parameter(description = "Payload de déconnexion")
//            @Valid @RequestBody LogOutRequestDto logoutRequest) {
//
//        log.info("Demande de déconnexion pour: {}", currentUser.getUsername());
//
//        // Supprimer le refresh token spécifique ou tous les tokens
//        if (logoutRequest.getRefreshToken() != null && !logoutRequest.getRefreshToken().isBlank()) {
//            // Déconnexion d'un appareil spécifique
//            refreshTokenService.findByToken(logoutRequest.getRefreshToken())
//                    .ifPresent(token -> {
//                        if (token.getUser().getId().equals(currentUser.getId())) {
//                            refreshTokenService.deleteById(token.getId());
//                            log.info("Refresh token supprimé pour: {}", currentUser.getUsername());
//                        }
//                    });
//        } else if (logoutRequest.isLogoutFromAllDevices()) {
//            // Déconnexion de tous les appareils
//            UserEntity user = userService.getUserById(currentUser.getId());
//            refreshTokenService.deleteByUser(user);
//            log.info("Tous les refresh tokens supprimés pour: {}", currentUser.getUsername());
//        }
//
//        // Nettoyer le contexte de sécurité
//        SecurityContextHolder.clearContext();
//
//        // TODO: Publier un événement de déconnexion
//        // applicationEventPublisher.publishEvent(new OnUserLogoutSuccessEvent(currentUser.getEmail()));
//
//        return ResponseEntity.ok(new ApiResponseDto(true, "Déconnexion réussie"));
//    }

    /**
     * Supprime le compte utilisateur
     */
    @DeleteMapping("/account")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "Supprime définitivement le compte utilisateur")
    public ResponseEntity<ApiResponseDto> deleteUserAccount(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @Valid @RequestBody DeleteAccountRequestDto deleteRequest) {

        log.warn("Demande de suppression de compte pour: {}", currentUser.getUsername());

        // Vérifier le mot de passe
        UserEntity user = userService.getUserById(currentUser.getId());
        if (!passwordEncoder.matches(deleteRequest.getPassword(), user.getPassword())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ApiResponseDto(false, "Mot de passe incorrect"));
        }

        // Supprimer tous les refresh tokens
        refreshTokenService.deleteByUser(user);

        // Désactiver le compte (soft delete) ou le supprimer complètement
        if (deleteRequest.isSoftDelete()) {
            userService.setUserActiveStatus(user.getId(), false);
            log.info("Compte désactivé pour: {}", currentUser.getUsername());
            return ResponseEntity.ok(new ApiResponseDto(true, "Compte désactivé avec succès"));
        } else {
            userService.deleteUser(user.getId());
            log.info("Compte supprimé définitivement pour: {}", currentUser.getUsername());
            return ResponseEntity.ok(new ApiResponseDto(true, "Compte supprimé définitivement"));
        }
    }

    /**
     * Récupère les tokens actifs de l'utilisateur
     */
    @GetMapping("/sessions")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "Liste toutes les sessions actives de l'utilisateur")
    public ResponseEntity<List<SessionInfoDto>> getUserSessions(
            @AuthenticationPrincipal CustomUserDetails currentUser) {

        log.info("Récupération des sessions pour: {}", currentUser.getUsername());

        UserEntity user = userService.getUserById(currentUser.getId());

        List<SessionInfoDto> sessions = refreshTokenService.findByUser(user).stream()
                .filter(token -> !token.isExpired())
                .map(token -> SessionInfoDto.builder()
                        .tokenId(token.getId())
                        .createdAt(token.getCreatedAt())
                        .lastUsedAt(token.getLastUsedDate())
                        .expiresAt(token.getExpiryDate())
                        .refreshCount(token.getRefreshCount())
                        .deviceInfo(token.getDeviceInfo())
                        .ipAddress(token.getIpAddress())
                        .build())
                .collect(Collectors.toList());

        return ResponseEntity.ok(sessions);
    }

//    /**
//     * Révoque une session spécifique
//     */
//    @DeleteMapping("/sessions/{sessionId}")
//    @PreAuthorize("hasRole('USER')")
//    @Operation(summary = "Révoque une session spécifique")
//    public ResponseEntity<ApiResponseDto> revokeSession(
//            @AuthenticationPrincipal CustomUserDetails currentUser,
//            @PathVariable Long sessionId) {
//
//        log.info("Révocation de la session {} pour: {}", sessionId, currentUser.getUsername());
//
//        refreshTokenService.findById(sessionId)
//                .filter(token -> token.getUser().getId().equals(currentUser.getId()))
//                .ifPresentOrElse(
//                        token -> {
//                            refreshTokenService.deleteById(token.getId());
//                            log.info("Session {} révoquée pour: {}", sessionId, currentUser.getUsername());
//                        },
//                        () -> log.warn("Session {} interoperable ou non autorisée pour: {}",
//                                sessionId, currentUser.getUsername())
//                );
//
//        return ResponseEntity.ok(new ApiResponseDto(true, "Session révoquée avec succès"));
//    }
}