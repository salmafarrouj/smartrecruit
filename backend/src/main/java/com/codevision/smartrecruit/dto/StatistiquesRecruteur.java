package com.codevision.smartrecruit.dto;

/** Statistiques du recruteur (AB#27). Le score moyen vaut null s'il n'y a aucune candidature. */
public record StatistiquesRecruteur(long offres, long offresActives, long candidatures, long enAttente, Double scoreMoyen) {
}
