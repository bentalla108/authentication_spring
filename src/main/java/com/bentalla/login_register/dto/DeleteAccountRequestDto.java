package com.bentalla.login_register.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class DeleteAccountRequestDto {
    @NotBlank(message = "Le mot de passe est requis pour supprimer le compte")
    private String password;

    private boolean softDelete = true; // Par défaut, désactiver plutôt que supprimer
}


