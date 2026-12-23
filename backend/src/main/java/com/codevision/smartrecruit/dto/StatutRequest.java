package com.codevision.smartrecruit.dto;

import com.codevision.smartrecruit.entity.StatutCandidature;
import jakarta.validation.constraints.NotNull;

/** Nouveau statut d'une candidature (AB#24). */
public record StatutRequest(@NotNull StatutCandidature statut) {
}
