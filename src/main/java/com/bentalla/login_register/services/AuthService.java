package com.bentalla.login_register.services;

import com.bentalla.login_register.dto.JwtTokenRefresh;
import com.bentalla.login_register.dto.LoginDto;
import com.bentalla.login_register.dto.RegistrationDto;
import com.bentalla.login_register.entity.CustomUserDetails;
import com.bentalla.login_register.entity.UserEntity;
import com.bentalla.login_register.exception.JwtTokenException;
import com.bentalla.login_register.exception.ResourceAlreadyInUseException;
import com.bentalla.login_register.security.jwt.JwtTokenService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final Logger logger = LoggerFactory.getLogger(AuthService.class);
    private final UserService userService;
    private final JwtTokenService tokenProvider;
    private final RefreshTokenService refreshTokenService;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
//    private final EmailVerificationTokenService emailVerificationTokenService;
//    private final PasswordResetTokenService passwordResetService;

    public Optional<UserEntity> registerUser(RegistrationDto newRegistrationRequest) {
        String newRegistrationRequestEmail = newRegistrationRequest.getEmail();
        if (userService.existsByEmail (newRegistrationRequestEmail)) {
            logger.error("Email already exists: {}", newRegistrationRequestEmail);
            throw new ResourceAlreadyInUseException("Email", "Address", newRegistrationRequestEmail);
        }
        logger.info("Trying to register new user [{}]", newRegistrationRequestEmail);
        UserEntity newUser = userService.createUser(newRegistrationRequest);
        UserEntity registeredNewUser = userService.save(newUser);
        return Optional.ofNullable(registeredNewUser);
    }

    /**
     * Checks if the given username already exists in the database repository or not
     *
     * @return true if the username  exists else false
     */
    public Boolean usernameAlreadyExists(String username) {
        return userService.existsByUsername(username);
    }
    /**
     * Checks if the given email already exists in the database repository or not
     *
     * @return true if the email exists else false
     */
    public Boolean emailAlreadyExists(String email) {
        return userService.existsByEmail(email);
    }

    /**
     * Authenticate user and log them in given a loginRequest
     */
    public Optional<Authentication> authenticateUser(LoginDto loginRequest) {
        return Optional.ofNullable(authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(loginRequest.getEmail(),
                loginRequest.getPassword())));
    }

    /**
     * Validates the password of the current logged in user with the given password
     */
    private Boolean currentPasswordMatches(UserEntity currentUser, String password) {
        return passwordEncoder.matches(password, currentUser.getPassword());
    }
    /**
     * Generates a JWT token for the validated client
     */
    public String generateToken(CustomUserDetails customUserDetails) {
        return tokenProvider.generateAccessToken(customUserDetails ,customUserDetails.getId() );
    }

    /**
     * Refresh the expired jwt token using a refresh token and device info. The
     * * refresh token is mapped to a specific device and if it is unexpired, can help
     * * generate a new jwt. If the refresh token is inactive for a device or it is expired,
     * * throw appropriate errors.
     */
    public Optional<String> refreshJwtToken(JwtTokenRefresh tokenRefreshRequest,
                                            CustomUserDetails customUserDetails) {
        String requestRefreshToken = tokenRefreshRequest.getRefreshToken();

        return refreshTokenService.findByToken(requestRefreshToken)
                .map(refreshToken -> {
                    // Vérifier l'expiration
                    refreshTokenService.verifyExpiration(refreshToken);

                    // Vérifier que le token appartient bien à l'utilisateur
                    if (!refreshToken.getUser().getId().equals(customUserDetails.getId())) {
                        throw new JwtTokenException(requestRefreshToken,
                                "Token n'appartient pas à cet utilisateur");
                    }

                    // Incrémenter le compteur
                    refreshTokenService.increaseCount(refreshToken);

                    // Générer un nouveau access token
                    return generateToken(customUserDetails);
                })
                .orElseThrow(() -> new JwtTokenException(requestRefreshToken,
                        "Refresh token introuvable. Veuillez vous reconnecter.")).describeConstable();
    }


}
