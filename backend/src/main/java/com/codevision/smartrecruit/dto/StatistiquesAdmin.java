package com.codevision.smartrecruit.dto;

/** Statistiques générales de la plateforme (AB#29). */
public record StatistiquesAdmin(long candidats, long recruteurs, long offres, long candidatures, long comptesDesactives) {
}
