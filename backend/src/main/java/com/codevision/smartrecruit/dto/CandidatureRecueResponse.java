package com.codevision.smartrecruit.dto;

import com.codevision.smartrecruit.entity.Candidat;
import com.codevision.smartrecruit.entity.Candidature;
import com.codevision.smartrecruit.entity.Matching;
import com.codevision.smartrecruit.entity.StatutCandidature;

import java.time.LocalDateTime;
import java.util.List;

/** Candidature vue par le recruteur, avec le score de matching (AB#23, AB#33). */
public record CandidatureRecueResponse(Long id, Long offreId, String candidat, String email, LocalDateTime datePostulation,
                                       StatutCandidature statut, Double score, List<String> correspondantes,
                                       List<String> manquantes, boolean aUnCv, String lettreMotivation) {

    public static CandidatureRecueResponse depuis(Candidature c) {
        Candidat candidat = c.getCandidat();
        Matching m = c.getMatching();
        return new CandidatureRecueResponse(c.getId(), c.getOffre().getId(),
                candidat.getPrenom() + " " + candidat.getNom(), candidat.getEmail(), c.getDatePostulation(),
                c.getStatut(),
                m == null ? null : m.getScore(),
                m == null ? List.of() : Listes.depuisTexte(m.getCompetencesCorrespondantes()),
                m == null ? List.of() : Listes.depuisTexte(m.getCompetencesManquantes()),
                candidat.getCv() != null, c.getLettreMotivation());
    }
}
