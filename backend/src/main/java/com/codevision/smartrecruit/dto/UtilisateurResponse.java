package com.codevision.smartrecruit.dto;

import com.codevision.smartrecruit.entity.Candidat;
import com.codevision.smartrecruit.entity.Competence;
import com.codevision.smartrecruit.entity.Recruteur;
import com.codevision.smartrecruit.entity.Role;
import com.codevision.smartrecruit.entity.Utilisateur;

import java.util.List;

/** Profil renvoyé au front-end (jamais le mot de passe). */
public record UtilisateurResponse(
        Long id,
        String prenom,
        String nom,
        String email,
        Role role,
        String telephone,
        String ville,
        String niveauEtude,
        String formation,
        Integer anneesExperience,
        List<String> competences,
        String poste,
        String entreprise) {

    public static UtilisateurResponse depuis(Utilisateur u) {
        String telephone = null, ville = null, niveauEtude = null, formation = null, poste = null, entreprise = null;
        Integer anneesExperience = null;
        List<String> competences = List.of();
        if (u instanceof Candidat c) {
            telephone = c.getTelephone();
            ville = c.getVille();
            niveauEtude = c.getNiveauEtude();
            formation = c.getFormation();
            anneesExperience = c.getAnneesExperience();
            competences = c.getCompetences().stream().map(Competence::getNom).sorted().toList();
        } else if (u instanceof Recruteur r) {
            telephone = r.getTelephone();
            poste = r.getPoste();
            entreprise = r.getEntreprise() != null ? r.getEntreprise().getNom() : null;
        }
        return new UtilisateurResponse(u.getId(), u.getPrenom(), u.getNom(), u.getEmail(), u.getRole(),
                telephone, ville, niveauEtude, formation, anneesExperience, competences, poste, entreprise);
    }
}
