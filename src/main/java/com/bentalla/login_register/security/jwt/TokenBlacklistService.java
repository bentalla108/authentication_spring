//package com.bentalla.login_register.security;
//
//
//import lombok.RequiredArgsConstructor;
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.cache.annotation.CacheEvict;
//import org.springframework.cache.annotation.Cacheable;
//import org.springframework.data.redis.core.RedisTemplate;
//import org.springframework.stereotype.Service;
//
//import java.util.Date;
//import java.util.concurrent.TimeUnit;
//
///**
// * Service pour gérer les tokens révoqués (logout)
// * Utilise Redis pour performance optimale
// */
//@Slf4j
//@Service
//@RequiredArgsConstructor
//public class TokenBlacklistService {
//
//    private final RedisTemplate<String, String> redisTemplate;
//    private final com.bentalla.login_register.security.jwt.JwtTokenService tokenService;
//
//    private static final String BLACKLIST_PREFIX = "blacklist:jwt:";
//
//    /**
//     * Ajoute un token à la blacklist lors du logout
//     */
//    public void blacklistToken(String token) {
//        try {
//            Date expiration = tokenService.extractExpiration(token);
//            long ttl = expiration.getTime() - System.currentTimeMillis();
//
//            if (ttl > 0) {
//                String key = BLACKLIST_PREFIX + token;
//                redisTemplate.opsForValue().set(key, "true", ttl, TimeUnit.MILLISECONDS);
//                log.info("Token blacklisted successfully");
//            }
//        } catch (Exception e) {
//            log.error("Error blacklisting token", e);
//        }
//    }
//
//    /**
//     * Vérifie si un token est blacklisté
//     */
//    @Cacheable(value = "blacklist", key = "#token")
//    public boolean isBlacklisted(String token) {
//        String key = BLACKLIST_PREFIX + token;
//        return Boolean.TRUE.equals(redisTemplate.hasKey(key));
//    }
//
//    /**
//     * Nettoie le cache périodiquement
//     */
//    @CacheEvict(value = "blacklist", allEntries = true)
//    public void evictCache() {
//        log.debug("Blacklist cache evicted");
//    }
//}
//
