package com.bentalla.login_register.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.RequiredArgsConstructor;

@Data
@Schema(name = "Token refresh Request", description = "The jwt token refresh request payload")
@RequiredArgsConstructor
public class JwtTokenRefresh {

    @NotBlank(message = "Refresh token cannot be blank")
    @Schema(name = "Valid refresh token passed during earlier successful authentications" ,
            allowableValues = "NonEmpty String")
    private String refreshToken;
}
