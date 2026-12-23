package com.codevision.smartrecruit.dto;

import com.codevision.smartrecruit.entity.Candidature;
import com.codevision.smartrecruit.entity.Offre;
import com.codevision.smartrecruit.entity.StatutCandidature;

import java.time.LocalDateTime;

/** Candidature vue par le candidat (AB#26). */
public record MaCandidatureResponse(Long id, Long offreId, String offreTitre, String entreprise, String localisation,
                                    LocalDateTime datePostulation, StatutCandidature statut) {

    public static MaCandidatureResponse depuis(Candidature c) {
        Offre o = c.getOffre();
        String entreprise = o.getRecruteur() != null && o.getRecruteur().getEntreprise() != null
                ? o.getRecruteur().getEntreprise().getNom() : null;
        return new MaCandidatureResponse(c.getId(), o.getId(), o.getTitre(), entreprise, o.getLocalisation(),
                c.getDatePostulation(), c.getStatut());
    }
}
