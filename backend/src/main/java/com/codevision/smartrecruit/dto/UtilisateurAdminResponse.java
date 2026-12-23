package com.codevision.smartrecruit.dto;

import com.codevision.smartrecruit.entity.Role;
import com.codevision.smartrecruit.entity.Utilisateur;

import java.time.LocalDateTime;

/** Compte vu par l'administrateur (AB#28). */
public record UtilisateurAdminResponse(Long id, String prenom, String nom, String email, Role role,
                                       boolean actif, LocalDateTime dateCreation) {

    public static UtilisateurAdminResponse depuis(Utilisateur u) {
        return new UtilisateurAdminResponse(u.getId(), u.getPrenom(), u.getNom(), u.getEmail(), u.getRole(),
                u.isActif(), u.getDateCreation());
    }
}
