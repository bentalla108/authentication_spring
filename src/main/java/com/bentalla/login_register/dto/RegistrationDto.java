package com.bentalla.login_register.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;

@Data
@Schema(name = "Registration Request", description = "The registration request (DTO) payload")

public class RegistrationDto {

    @NotBlank(message = "Registration username can be null but not blank")
    @Schema(name = "username", description = "A valid  username", allowableValues = "NonEmpty String" , example = "bentalla")
    private String username;

    @NotBlank(message = "Registration email can be null but not blank")
    @Schema(name = "email", allowableValues = "NonEmpty String" ,example = "bentalla@dev.com" ,
            description = "A valid email address")
    private String email;

    @NotNull(message = "Registration password cannot be null")
    @Schema(name ="password" , description = "A valid password string", allowableValues = "NonEmpty String")
    private String password;

    @NotNull(message = "Specify whether the user has to be registered as an admin or not")
    @Schema(description = "Flag denoting whether the user is an admin or not",name = "registerAsAdmin",
            type = "boolean", allowableValues = "true, false")
    private Boolean registerAsAdmin;

}
