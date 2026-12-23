package com.codevision.smartrecruit.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

import java.util.List;

/** Modification du profil (AB#14). Les champs propres au candidat ou au recruteur sont ignorés pour les autres rôles. */
public record ProfilUpdateRequest(
        @NotBlank String prenom,
        @NotBlank String nom,
        String telephone,
        String ville,
        String niveauEtude,
        String formation,
        @Min(0) Integer anneesExperience,
        List<String> competences,
        String poste) {
}
