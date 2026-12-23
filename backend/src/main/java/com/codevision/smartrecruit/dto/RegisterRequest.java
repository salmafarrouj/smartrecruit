package com.codevision.smartrecruit.dto;

import com.codevision.smartrecruit.entity.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Inscription d'un candidat (AB#10) ou d'un recruteur avec son entreprise (AB#11). */
public record RegisterRequest(
        @NotNull Role role,
        @NotBlank String prenom,
        @NotBlank String nom,
        @NotBlank @Email String email,
        @NotBlank @Size(min = 8, message = "Le mot de passe doit contenir au moins 8 caractères") String motDePasse,
        String entreprise,
        String poste) {
}
