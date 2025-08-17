package com.bentalla.login_register.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(
        name = "JwtTokenResponse",
        description = "JWT Authentication token response containing access and refresh tokens"
)
public class JwtTokenDto {

    @JsonProperty("access_token")
    @Schema(
            description = "JWT access token used for API authentication",
            example = "eyJhbGciOiJIUzUxMiJ9.eyJzdWIiOiJqb2huLmRvZUBleGFtcGxlLmNvbSIsImlhdCI6MTcwNTc1MDgwMCwiZXhwIjoxNzA1NzUxNzAwfQ.KgSpJfqx9iFLg9ybj3DeNWfYgXHBW8mRgB4gSN8Yo2E",

            accessMode = Schema.AccessMode.READ_ONLY
    )
    private String accessToken;

    @JsonProperty("refresh_token")
    @Schema(
            description = "Refresh token used to obtain new access tokens",
            example = "550e8400-e29b-41d4-a716-446655440000",

            accessMode = Schema.AccessMode.READ_ONLY
    )
    private String refreshToken;

    @JsonProperty("token_type")
    @Builder.Default
    @Schema(
            description = "Type of token (always 'Bearer' for JWT)",
            example = "Bearer",
            defaultValue = "Bearer",
            allowableValues = {"Bearer"},
            accessMode = Schema.AccessMode.READ_ONLY
    )
    private String tokenType = "Bearer";

    @JsonProperty("expires_in")
    @Schema(
            description = "Access token expiration time in seconds",
            example = "900",
            minimum = "0",
            implementation = Long.class,
            accessMode = Schema.AccessMode.READ_ONLY
    )
    private Long expiresIn;

    @JsonProperty("refresh_expires_in")
    @Schema(
            description = "Refresh token expiration time in seconds (optional)",
            example = "604800",

            minimum = "0",
            implementation = Long.class,
            accessMode = Schema.AccessMode.READ_ONLY
    )
    private Long refreshExpiresIn;

    @JsonProperty("scope")
    @Schema(
            description = "OAuth2 scopes granted to the token (optional)",
            example = "read write admin",

            accessMode = Schema.AccessMode.READ_ONLY
    )
    private String scope;

    @JsonProperty("issued_at")
    @Schema(
            description = "Timestamp when the token was issued (ISO 8601 format)",
            example = "2024-01-20T10:30:00Z",

            type = "string",
            format = "date-time",
            accessMode = Schema.AccessMode.READ_ONLY
    )
    private String issuedAt;
}