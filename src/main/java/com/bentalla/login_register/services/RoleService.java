
// ===== RoleService.java =====
package com.bentalla.login_register.services;

import com.bentalla.login_register.entity.RoleEntity;
import com.bentalla.login_register.exception.RoleNotFoundException;
import com.bentalla.login_register.repository.RoleRepository;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RoleService {

    private final RoleRepository roleRepository;

    /**
     * Vérifie si un rôle existe par son nom
     *
     * @param roleName le nom du rôle
     * @return true si le rôle existe, false sinon
     */
    public boolean existsByName(@NotBlank String roleName) {
        log.debug("Vérification de l'existence du rôle: {}", roleName);
        return roleRepository.existsByRole(roleName);
    }

    /**
     * Récupère tous les rôles
     *
     * @return collection de tous les rôles
     */
    @Cacheable("roles")
    public Collection<RoleEntity> findAll() {
        log.debug("Récupération de tous les rôles");
        Collection<RoleEntity> roles = roleRepository.findAll();
        log.debug("Nombre de rôles trouvés: {}", roles.size());
        return roles;
    }

    /**
     * Trouve un rôle par son nom
     *
     * @param roleName le nom du rôle
     * @return Optional contenant le rôle s'il existe
     */
    public Optional<RoleEntity> findByName(@NotBlank String roleName) {
        log.debug("Recherche du rôle: {}", roleName);
        return roleRepository.findByRole(roleName);
    }

    /**
     * Récupère un rôle par son nom ou lance une exception
     *
     * @param roleName le nom du rôle
     * @return le rôle trouvé
     * @throws RoleNotFoundException si le rôle n'existe pas
     */
    public RoleEntity getRoleByName(@NotBlank String roleName) {
        return findByName(roleName)
                .orElseThrow(() -> new RoleNotFoundException("Rôle non trouvé: " + roleName));
    }

    /**
     * Crée un nouveau rôle
     *
     * @param role le rôle à créer
     * @return le rôle créé
     */
    @Transactional
    public RoleEntity createRole(RoleEntity role) {
        log.info("Création d'un nouveau rôle: {}", role.getRole().name());
        return roleRepository.save(role);
    }
}