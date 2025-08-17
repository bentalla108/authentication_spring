

package com.bentalla.login_register.security.jwt;

import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Service principal pour la génération et parsing des JWT
 * Combine les meilleures pratiques d'Accolite et Bentalla
 */
@Slf4j
@Service
public class JwtTokenService {

    private static final String AUTHORITIES_KEY = "auth";
    private static final String USER_ID_KEY = "userId";
    private static final String TOKEN_TYPE_KEY = "type";

    @Value("${app.jwt.secret}")
    private String secret;

    /**
     * -- GETTER --
     *  Retourne la durée d'expiration pour le client
     */
    @Getter
    @Value("${app.jwt.access-token-expiration:900000}") // 15 minutes
    private long accessTokenExpiration;

    @Getter
    @Value("${app.jwt.refresh-token-expiration:604800000}") // 7 jours
    private long refreshTokenExpiration;

    @Value("${app.jwt.issuer:login-register-app}")
    private String issuer;

    /**
     * Génère un access token avec les authorities
     */
    public String generateAccessToken(UserDetails userDetails, Long userId) {
        Map<String, Object> claims = new HashMap<>();
        claims.put(AUTHORITIES_KEY, getAuthoritiesString(userDetails));
        claims.put(USER_ID_KEY, userId);
        claims.put(TOKEN_TYPE_KEY, "ACCESS");

        return createToken(claims, userDetails.getUsername(), accessTokenExpiration);
    }

    /**
     * Génère un refresh token (sans authorities pour plus de sécurité)
     */
    public String generateRefreshToken(UserDetails userDetails, Long userId) {
        Map<String, Object> claims = new HashMap<>();
        claims.put(USER_ID_KEY, userId);
        claims.put(TOKEN_TYPE_KEY, "REFRESH");

        return createToken(claims, userDetails.getUsername(), refreshTokenExpiration);
    }

    /**
     * Crée un token JWT avec les claims spécifiés
     */
    private String createToken(Map<String, Object> claims, String subject, long expiration) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + expiration);

        return Jwts.builder()
                .setClaims(claims)
                .setSubject(subject)
                .setIssuer(issuer)
                .setIssuedAt(now)
                .setExpiration(expiryDate)
                .signWith(getSigningKey(), SignatureAlgorithm.HS512)
                .compact();
    }

    /**
     * Extrait le username du token
     */
    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    /**
     * Extrait l'ID utilisateur du token
     */
    public Long extractUserId(String token) {
        Claims claims = extractAllClaims(token);
        return claims.get(USER_ID_KEY, Long.class);
    }

    /**
     * Extrait les authorities du token
     */
    public Collection<? extends GrantedAuthority> extractAuthorities(String token) {
        Claims claims = extractAllClaims(token);
        String authoritiesString = claims.get(AUTHORITIES_KEY, String.class);

        if (authoritiesString == null) {
            return Collections.emptyList();
        }

        return Arrays.stream(authoritiesString.split(","))
                .map(SimpleGrantedAuthority::new)
                .collect(Collectors.toList());
    }

    /**
     * Vérifie si le token est de type ACCESS
     */
    public boolean isAccessToken(String token) {
        Claims claims = extractAllClaims(token);
        return "ACCESS".equals(claims.get(TOKEN_TYPE_KEY, String.class));
    }

    /**
     * Vérifie si le token est de type REFRESH
     */
    public boolean isRefreshToken(String token) {
        Claims claims = extractAllClaims(token);
        return "REFRESH".equals(claims.get(TOKEN_TYPE_KEY, String.class));
    }

    /**
     * Valide un token
     */
    public boolean isTokenValid(String token, UserDetails userDetails) {
        final String username = extractUsername(token);
        return (username.equals(userDetails.getUsername())) && !isTokenExpired(token);
    }

    /**
     * Vérifie si le token est expiré
     */
    private boolean isTokenExpired(String token) {
        return extractExpiration(token).before(new Date());
    }

    /**
     * Extrait la date d'expiration
     */
    public Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }

    /**
     * Extrait un claim spécifique
     */
    public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        final Claims claims = extractAllClaims(token);
        return claimsResolver.apply(claims);
    }

    /**
     * Extrait tous les claims du token
     */
    public Claims extractAllClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(getSigningKey())
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    /**
     * Génère la clé de signature sécurisée
     * Utilise Keys.hmacShaKeyFor pour une meilleure sécurité
     */
    private SecretKey getSigningKey() {
        byte[] keyBytes = Decoders.BASE64.decode(secret);
        return Keys.hmacShaKeyFor(keyBytes);
    }

    /**
     * Convertit les authorities en string
     */
    private String getAuthoritiesString(UserDetails userDetails) {
        return userDetails.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.joining(","));
    }

}