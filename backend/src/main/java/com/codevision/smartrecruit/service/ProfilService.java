package com.codevision.smartrecruit.service;

import com.codevision.smartrecruit.dto.ProfilUpdateRequest;
import com.codevision.smartrecruit.dto.UtilisateurResponse;
import com.codevision.smartrecruit.entity.Candidat;
import com.codevision.smartrecruit.entity.Competence;
import com.codevision.smartrecruit.entity.Recruteur;
import com.codevision.smartrecruit.entity.Utilisateur;
import com.codevision.smartrecruit.repository.CompetenceRepository;
import com.codevision.smartrecruit.repository.UtilisateurRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Consultation et modification du profil de l'utilisateur connecté (AB#14). */
@Service
public class ProfilService {

    private final UtilisateurRepository utilisateurs;
    private final CompetenceRepository competences;
    private final CandidatureService candidatures;

    public ProfilService(UtilisateurRepository utilisateurs, CompetenceRepository competences,
                         CandidatureService candidatures) {
        this.utilisateurs = utilisateurs;
        this.competences = competences;
        this.candidatures = candidatures;
    }

    @Transactional(readOnly = true)
    public UtilisateurResponse lire(Long idUtilisateur) {
        return UtilisateurResponse.depuis(trouver(idUtilisateur));
    }

    @Transactional
    public UtilisateurResponse modifier(Long idUtilisateur, ProfilUpdateRequest demande) {
        Utilisateur utilisateur = trouver(idUtilisateur);
        utilisateur.setPrenom(demande.prenom().trim());
        utilisateur.setNom(demande.nom().trim());

        if (utilisateur instanceof Candidat candidat) {
            candidat.setTelephone(demande.telephone());
            candidat.setVille(demande.ville());
            candidat.setNiveauEtude(demande.niveauEtude());
            candidat.setFormation(demande.formation());
            candidat.setAnneesExperience(demande.anneesExperience());
            if (demande.competences() != null) {
                candidat.getCompetences().clear();
                for (String nom : demande.competences()) {
                    if (nom != null && !nom.isBlank()) {
                        candidat.getCompetences().add(trouverOuCreerCompetence(nom.trim()));
                    }
                }
            }
        } else if (utilisateur instanceof Recruteur recruteur) {
            recruteur.setTelephone(demande.telephone());
            recruteur.setPoste(demande.poste());
        }
        Utilisateur enregistre = utilisateurs.save(utilisateur);
        if (utilisateur instanceof Candidat && demande.competences() != null) {
            // Les compétences du profil comptent dans le score : on le recalcule
            candidatures.recalculerScores(enregistre.getId());
        }
        return UtilisateurResponse.depuis(enregistre);
    }

    private Utilisateur trouver(Long idUtilisateur) {
        return utilisateurs.findById(idUtilisateur)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Utilisateur introuvable"));
    }

    private Competence trouverOuCreerCompetence(String nom) {
        return competences.findByNomIgnoreCase(nom)
                .orElseGet(() -> competences.save(new Competence(nom, null)));
    }
}
