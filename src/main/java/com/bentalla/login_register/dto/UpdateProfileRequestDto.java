
// UpdateProfileRequest.java
package com.bentalla.login_register.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpdateProfileRequestDto {
    @Size(min = 3, max = 50, message = "Le nom d'utilisateur doit contenir entre 3 et 50 caractères")
    private String username;

    // Ajouter d'autres champs modifiables si nécessaire
}

