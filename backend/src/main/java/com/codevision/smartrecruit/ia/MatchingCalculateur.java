package com.codevision.smartrecruit.ia;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Calcul du score de matching (AB#32), identique à ia-module/matching.py :
 * score = compétences de l'offre possédées par le candidat / compétences demandées.
 * Exemple : 3 compétences sur 4 -> 75 %. Le score est une aide à la décision.
 */
public final class MatchingCalculateur {

    private MatchingCalculateur() {
    }

    public static ResultatMatching calculer(Collection<String> competencesCandidat, Collection<String> competencesOffre) {
        Set<String> candidat = competencesCandidat.stream()
                .map(CompetencesReferentiel::normaliser)
                .filter(c -> !c.isEmpty())
                .collect(Collectors.toSet());

        // Clé de comparaison -> nom affiché (tel que saisi dans l'offre), sans doublon
        Map<String, String> offre = new LinkedHashMap<>();
        for (String c : competencesOffre) {
            String cle = CompetencesReferentiel.normaliser(c);
            if (!cle.isEmpty()) {
                offre.putIfAbsent(cle, c.trim());
            }
        }
        if (offre.isEmpty()) {
            return new ResultatMatching(0.0, List.of(), List.of());
        }

        List<String> correspondantes = new ArrayList<>();
        List<String> manquantes = new ArrayList<>();
        offre.forEach((cle, nom) -> (candidat.contains(cle) ? correspondantes : manquantes).add(nom));
        correspondantes.sort(String.CASE_INSENSITIVE_ORDER);
        manquantes.sort(String.CASE_INSENSITIVE_ORDER);

        double score = Math.round(correspondantes.size() * 1000.0 / offre.size()) / 10.0;
        return new ResultatMatching(score, correspondantes, manquantes);
    }
}
