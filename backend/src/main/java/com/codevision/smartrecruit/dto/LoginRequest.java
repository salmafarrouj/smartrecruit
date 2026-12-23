package com.codevision.smartrecruit.dto;

import jakarta.validation.constraints.NotBlank;

/** Connexion (AB#12). */
public record LoginRequest(@NotBlank String email, @NotBlank String motDePasse) {
}
