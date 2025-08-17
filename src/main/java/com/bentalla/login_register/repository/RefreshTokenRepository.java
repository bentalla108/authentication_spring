package com.bentalla.login_register.repository;

import com.bentalla.login_register.entity.UserEntity;
import com.bentalla.login_register.entity.token.RefreshTokenEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface RefreshTokenRepository extends JpaRepository<RefreshTokenEntity, Long> {

    Optional<RefreshTokenEntity> findByToken(String token);

    List<RefreshTokenEntity> findByUser(UserEntity user);

    List<RefreshTokenEntity> findByUserAndExpiryDateAfter(UserEntity user, Instant date);

    boolean existsByToken(String token);

    boolean existsByUserAndExpiryDateAfter(UserEntity user, Instant date);

    @Modifying
    @Query("DELETE FROM RefreshTokenEntity rt WHERE rt.user = :user")
    void deleteByUser(@Param("user") UserEntity user);

    @Modifying
    @Query("DELETE FROM RefreshTokenEntity rt WHERE rt.user.id = :userId")
    void deleteByUserId(@Param("userId") Long userId);

    @Modifying
    @Query("DELETE FROM RefreshTokenEntity rt WHERE rt.expiryDate < :now")
    int deleteByExpiryDateBefore(@Param("now") Instant now);

    @Modifying
    @Query("DELETE FROM RefreshTokenEntity rt WHERE rt.user = :user AND rt.expiryDate < :now")
    int deleteByUserAndExpiryDateBefore(@Param("user") UserEntity user, @Param("now") Instant now);

    // Limite le nombre de tokens par utilisateur
    @Query("SELECT COUNT(rt) FROM RefreshTokenEntity rt WHERE rt.user = :user")
    long countByUser(@Param("user") UserEntity user);
}