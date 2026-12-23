package com.codevision.smartrecruit.ia;

import java.util.List;

/** Score de matching (0 à 100) avec les compétences correspondantes et manquantes de l'offre. */
public record ResultatMatching(double score, List<String> correspondantes, List<String> manquantes) {
}
