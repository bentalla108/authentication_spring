// ===== UserService.java =====
package com.bentalla.login_register.services;

import com.bentalla.login_register.dto.RegistrationDto;
import com.bentalla.login_register.entity.RoleEntity;
import com.bentalla.login_register.entity.UserEntity;
import com.bentalla.login_register.event.UserDeletionEvent;
import com.bentalla.login_register.exception.UserAlreadyExistsException;
import com.bentalla.login_register.exception.UserNotFoundException;
import com.bentalla.login_register.repository.UserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;


import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Validated
@Transactional(readOnly = true)
public class UserService {
    private final PasswordEncoder passwordEncoder;
    private final UserRepository userRepository;
    private final RoleService roleService;
    private final ApplicationEventPublisher eventPublisher;  // Add this

    // Constantes
    private static final boolean DEFAULT_ACTIVE_STATUS = true;
    private static final boolean DEFAULT_EMAIL_VERIFIED_STATUS = false;

    /**
     * Recherche un utilisateur par nom d'utilisateur
     *
     * @param username le nom d'utilisateur
     * @return Optional contenant l'utilisateur s'il existe
     */
    public Optional<UserEntity> findByUsername(@NotBlank String username) {
        log.debug("Recherche de l'utilisateur avec le username: {}", username);
        return userRepository.findByUsername(username);
    }

    /**
     * Recherche un utilisateur par email
     *
     * @param email l'adresse email
     * @return Optional contenant l'utilisateur s'il existe
     */
    public Optional<UserEntity> findByEmail(@Email @NotBlank String email) {
        log.debug("Recherche de l'utilisateur avec l'email: {}", email);
        return userRepository.findByEmail(email.toLowerCase());
    }

    /**
     * Recherche un utilisateur par ID
     *
     * @param id l'identifiant de l'utilisateur
     * @return Optional contenant l'utilisateur s'il existe
     */
    public Optional<UserEntity> findById(Long id) {
        if (id == null) {
            log.warn("Tentative de recherche avec un ID null");
            return Optional.empty();
        }
        log.debug("Recherche de l'utilisateur avec l'ID: {}", id);
        return userRepository.findById(id);
    }

    /**
     * Récupère un utilisateur par ID ou lance une exception
     *
     * @param id l'identifiant de l'utilisateur
     * @return l'utilisateur trouvé
     * @throws UserNotFoundException si l'utilisateur n'existe pas
     */
    public UserEntity getUserById(Long id) {
        return findById(id)
                .orElseThrow(() -> new UserNotFoundException("Utilisateur non trouvé avec l'ID: " + id));
    }

    /**
     * Sauvegarde ou met à jour un utilisateur
     *
     * @param user l'utilisateur à sauvegarder
     * @return l'utilisateur sauvegardé
     */
    @Transactional
    public UserEntity save(@Valid UserEntity user) {
        log.info("Sauvegarde de l'utilisateur: {}", user.getUsername());
        return userRepository.save(user);
    }

    /**
     * Vérifie si un email existe déjà
     *
     * @param email l'adresse email à vérifier
     * @return true si l'email existe, false sinon
     */
    public boolean existsByEmail(@Email @NotBlank String email) {
        return userRepository.existsByEmail(email.toLowerCase());
    }

    /**
     * Vérifie si un nom d'utilisateur existe déjà
     *
     * @param username le nom d'utilisateur à vérifier
     * @return true si le username existe, false sinon
     */
    public boolean existsByUsername(@NotBlank String username) {
        return userRepository.existsByUsername(username);
    }

    /**
     * Crée un nouvel utilisateur à partir d'une demande d'inscription
     *
     * @param registerRequest les données d'inscription
     * @return le nouvel utilisateur créé
     * @throws UserAlreadyExistsException si l'email ou le username existe déjà
     */
    @Transactional
    public UserEntity createUser(@Valid RegistrationDto registerRequest) {
        log.info("Création d'un nouvel utilisateur: {}", registerRequest.getUsername());

        // Validation de l'unicité
        validateUserUniqueness(registerRequest);

        // Création de l'utilisateur
        UserEntity newUser = buildNewUser(registerRequest);

        // Sauvegarde
        UserEntity savedUser = save(newUser);
        log.info("Utilisateur créé avec succès: ID={}, Username={}",
                savedUser.getId(), savedUser.getUsername());

        return savedUser;
    }

    /**
     * Valide que l'email et le username sont uniques
     */
    private void validateUserUniqueness(RegistrationDto registerRequest) {
        if (existsByEmail(registerRequest.getEmail())) {
            log.warn("Tentative de création avec un email existant: {}", registerRequest.getEmail());
            throw new UserAlreadyExistsException("L'email est déjà utilisé");
        }

        if (existsByUsername(registerRequest.getUsername())) {
            log.warn("Tentative de création avec un username existant: {}", registerRequest.getUsername());
            throw new UserAlreadyExistsException("Le nom d'utilisateur est déjà pris");
        }
    }

    /**
     * Construit un nouvel objet UserEntity
     */
    private UserEntity buildNewUser(RegistrationDto registerRequest) {
        UserEntity newUser = new UserEntity();
        newUser.setEmail(registerRequest.getEmail().toLowerCase());
        newUser.setPassword(passwordEncoder.encode(registerRequest.getPassword()));
        newUser.setUsername(registerRequest.getUsername());
        newUser.setActive(DEFAULT_ACTIVE_STATUS);
        newUser.setEmailVerified(DEFAULT_EMAIL_VERIFIED_STATUS);

        // Attribution des rôles
        Set<RoleEntity> roles = getRolesForNewUser(registerRequest.getRegisterAsAdmin());
        newUser.addRoles(roles);

        return newUser;
    }

    /**
     * Détermine les rôles à attribuer au nouvel utilisateur
     *
     * @param isAdmin true si l'utilisateur doit être admin
     * @return ensemble des rôles à attribuer
     */
    private Set<RoleEntity> getRolesForNewUser(Boolean isAdmin) {
        Set<RoleEntity> allRoles = new HashSet<>(roleService.findAll());

        if (Boolean.FALSE.equals(isAdmin)) {
            allRoles = allRoles.stream()
                    .filter(role -> !role.isAdminRole())
                    .collect(Collectors.toSet());
        }

        log.debug("Rôles attribués au nouvel utilisateur: {}",
                allRoles.stream()
                        .map(role -> role.getRole().name())
                        .collect(Collectors.joining(", ")));


        return allRoles;
    }

    /**
     * Met à jour le mot de passe d'un utilisateur
     *
     * @param userId l'ID de l'utilisateur
     * @param newPassword le nouveau mot de passe
     */
    @Transactional
    public void updatePassword(Long userId, String newPassword) {
        log.info("Mise à jour du mot de passe pour l'utilisateur ID: {}", userId);
        UserEntity user = getUserById(userId);
        user.setPassword(passwordEncoder.encode(newPassword));
        save(user);
    }

    /**
     * Active ou désactive un utilisateur
     *
     * @param userId l'ID de l'utilisateur
     * @param active le statut actif
     */
    @Transactional
    public void setUserActiveStatus(Long userId, boolean active) {
        log.info("Changement du statut actif pour l'utilisateur ID: {} -> {}", userId, active);
        UserEntity user = getUserById(userId);
        user.setActive(active);
        save(user);
    }

    /**
     * Marque l'email d'un utilisateur comme vérifié
     *
     * @param userId l'ID de l'utilisateur
     */
    @Transactional
    public void verifyUserEmail(Long userId) {
        log.info("Vérification de l'email pour l'utilisateur ID: {}", userId);
        UserEntity user = getUserById(userId);
        user.setEmailVerified(true);
        save(user);
    }

//    /**
//     * Trouve tous les utilisateurs ayant le rôle ADMIN
//     */
//    public List<UserEntity> findAllAdmins() {
//        // À implémenter selon votre structure de base de données
//        // Option 1: Requête personnalisée dans UserRepository
//        // Option 2: Filtrer tous les utilisateurs
//        return userRepository.findByRolesRole(RoleEntity.roleName.ADMIN);
//                .orElseThrow(() -> new UserNotFoundException("Aucun utilisateur admin trouvé"));
//    }

    /**
     * Supprime définitivement un utilisateur
     */
    @Transactional
    public void deleteUser(Long userId) {
        log.warn("Suppression définitive de l'utilisateur ID: {}", userId);

        // Supprimer d'abord les dépendances (tokens, etc.)
        UserEntity user = getUserById(userId);
        eventPublisher.publishEvent(new UserDeletionEvent(userId, user.getUsername()));


        // Puis supprimer l'utilisateur
        userRepository.deleteById(userId);
    }
}


