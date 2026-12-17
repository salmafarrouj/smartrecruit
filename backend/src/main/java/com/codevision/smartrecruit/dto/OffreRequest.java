package com.codevision.smartrecruit.dto;

import com.codevision.smartrecruit.entity.TypeContrat;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.List;

/** Données envoyées par le formulaire « Publier une offre » (user story AB#16). */
public record OffreRequest(
        @NotBlank String titre,
        @NotBlank String description,
        @NotBlank String localisation,
        @NotNull TypeContrat typeContrat,
        @Min(0) Integer experienceRequise,
        @NotNull @Future LocalDate dateLimite,
        @NotEmpty List<@NotBlank String> competences,
        Long recruteurId) {
}
