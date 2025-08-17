package com.bentalla.login_register.dto;


import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
@AllArgsConstructor
@Schema(name = "Login Request", description = "The login request payload")
public class LoginDto {

    @NotBlank(message = "Login Username can be null but not blank")
    @Schema(name = "Registered username", allowableValues = "NonEmpty String")
    private String username;

    @NotBlank(message = "Login Email can be null but not blank")
    @Schema(name = "User registered email",  allowableValues = "NonEmpty String")
    private String email;

    @NotNull(message = "Login password cannot be blank")
    @Schema(name = "Valid user password", allowableValues = "NonEmpty String")
    private String password;
}
