package com.bentalla.login_register.repository;

import com.bentalla.login_register.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<UserEntity, Long> {
    // This interface will automatically provide CRUD operations for UserEntity
    // Additional custom query methods can be defined here if needed
    Optional<UserEntity> findByUsername(String username);

    Boolean existsByEmail(String email);

    Optional<UserEntity> findByEmail(String email);

    Boolean existsByUsername(String username);
}
