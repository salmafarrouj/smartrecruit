package com.codevision.smartrecruit.dto;

import com.codevision.smartrecruit.entity.Competence;
import com.codevision.smartrecruit.entity.Offre;
import com.codevision.smartrecruit.entity.TypeContrat;

import java.time.LocalDate;
import java.util.List;

/** Offre renvoyée par l'API (sans les relations JPA, pour éviter les boucles JSON). */
public record OffreResponse(
        Long id,
        String titre,
        String description,
        String localisation,
        TypeContrat typeContrat,
        Integer experienceRequise,
        LocalDate datePublication,
        LocalDate dateLimite,
        List<String> competences,
        String entreprise,
        int nombreCandidatures) {

    public static OffreResponse depuis(Offre offre) {
        var recruteur = offre.getRecruteur();
        String entreprise = recruteur != null && recruteur.getEntreprise() != null
                ? recruteur.getEntreprise().getNom() : null;
        return new OffreResponse(
                offre.getId(), offre.getTitre(), offre.getDescription(), offre.getLocalisation(),
                offre.getTypeContrat(), offre.getExperienceRequise(),
                offre.getDatePublication(), offre.getDateLimite(),
                offre.getCompetencesRequises().stream().map(Competence::getNom).sorted().toList(),
                entreprise,
                offre.getCandidatures() == null ? 0 : offre.getCandidatures().size());
    }
}
