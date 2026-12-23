package com.codevision.smartrecruit.service;

import com.codevision.smartrecruit.dto.StatistiquesAdmin;
import com.codevision.smartrecruit.dto.StatistiquesRecruteur;
import com.codevision.smartrecruit.dto.UtilisateurAdminResponse;
import com.codevision.smartrecruit.entity.Candidature;
import com.codevision.smartrecruit.entity.Offre;
import com.codevision.smartrecruit.entity.Role;
import com.codevision.smartrecruit.entity.StatutCandidature;
import com.codevision.smartrecruit.entity.Utilisateur;
import com.codevision.smartrecruit.repository.CandidatureRepository;
import com.codevision.smartrecruit.repository.OffreRepository;
import com.codevision.smartrecruit.repository.UtilisateurRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Objects;
import java.util.OptionalDouble;

/** Tableaux de bord (sprint 6) : statistiques du recruteur (AB#27), gestion des comptes (AB#28) et statistiques globales (AB#29). */
@Service
public class StatistiquesService {

    private final OffreRepository offres;
    private final CandidatureRepository candidatures;
    private final UtilisateurRepository utilisateurs;

    public StatistiquesService(OffreRepository offres, CandidatureRepository candidatures, UtilisateurRepository utilisateurs) {
        this.offres = offres;
        this.candidatures = candidatures;
        this.utilisateurs = utilisateurs;
    }

    @Transactional(readOnly = true)
    public StatistiquesRecruteur recruteur(Long recruteurId) {
        List<Offre> mesOffres = offres.findByRecruteurId(recruteurId);
        List<Candidature> recues = candidatures.findByOffreRecruteurId(recruteurId);
        OptionalDouble moyenne = recues.stream()
                .map(c -> c.getMatching() == null ? null : c.getMatching().getScore())
                .filter(Objects::nonNull)
                .mapToDouble(Double::doubleValue)
                .average();
        return new StatistiquesRecruteur(
                mesOffres.size(),
                mesOffres.stream().filter(o -> !o.estExpiree()).count(),
                recues.size(),
                recues.stream().filter(c -> c.getStatut() == StatutCandidature.EN_ATTENTE).count(),
                moyenne.isPresent() ? Math.round(moyenne.getAsDouble() * 10) / 10.0 : null);
    }

    @Transactional(readOnly = true)
    public StatistiquesAdmin admin() {
        return new StatistiquesAdmin(
                utilisateurs.countByRole(Role.CANDIDAT),
                utilisateurs.countByRole(Role.RECRUTEUR),
                offres.count(),
                candidatures.count(),
                utilisateurs.findAll().stream().filter(u -> !u.isActif()).count());
    }

    @Transactional(readOnly = true)
    public List<UtilisateurAdminResponse> utilisateurs() {
        return utilisateurs.findAll(Sort.by(Sort.Direction.ASC, "id")).stream()
                .map(UtilisateurAdminResponse::depuis).toList();
    }

    /** AB#28 : désactiver ou réactiver un compte. Un administrateur ne peut pas se désactiver lui-même. */
    @Transactional
    public UtilisateurAdminResponse changerActif(Long adminId, Long utilisateurId, boolean actif) {
        if (adminId.equals(utilisateurId) && !actif) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vous ne pouvez pas désactiver votre propre compte");
        }
        Utilisateur u = utilisateurs.findById(utilisateurId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Utilisateur introuvable"));
        u.setActif(actif);
        return UtilisateurAdminResponse.depuis(utilisateurs.save(u));
    }
}
