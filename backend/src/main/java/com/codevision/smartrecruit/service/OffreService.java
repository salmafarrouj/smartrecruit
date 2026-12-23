package com.codevision.smartrecruit.service;

import com.codevision.smartrecruit.dto.OffreRequest;
import com.codevision.smartrecruit.dto.OffreResponse;
import com.codevision.smartrecruit.entity.Competence;
import com.codevision.smartrecruit.entity.Offre;
import com.codevision.smartrecruit.entity.Recruteur;
import com.codevision.smartrecruit.entity.TypeContrat;
import com.codevision.smartrecruit.repository.CompetenceRepository;
import com.codevision.smartrecruit.repository.OffreRepository;
import com.codevision.smartrecruit.repository.RecruteurRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Gestion des offres d'emploi : publication (AB#16), gestion par le recruteur (AB#17), recherche (AB#18) et détail (AB#19). */
@Service
public class OffreService {

    private final OffreRepository offreRepository;
    private final CompetenceRepository competenceRepository;
    private final RecruteurRepository recruteurRepository;

    public OffreService(OffreRepository offreRepository,
                        CompetenceRepository competenceRepository,
                        RecruteurRepository recruteurRepository) {
        this.offreRepository = offreRepository;
        this.competenceRepository = competenceRepository;
        this.recruteurRepository = recruteurRepository;
    }

    @Transactional
    public OffreResponse publier(OffreRequest demande) {
        return publier(demande, demande.recruteurId());
    }

    /** Publie l'offre pour le recruteur indiqué (le recruteur connecté, côté API). */
    @Transactional
    public OffreResponse publier(OffreRequest demande, Long recruteurId) {
        Offre offre = new Offre();
        offre.setRecruteur(trouverRecruteur(recruteurId));
        appliquer(offre, demande);
        return OffreResponse.depuis(offreRepository.save(offre));
    }

    /** Liste publique (AB#18) : offres non expirées, filtrées par mot-clé, ville et type de contrat. */
    @Transactional(readOnly = true)
    public List<OffreResponse> rechercher(String motCle, String ville, TypeContrat typeContrat) {
        String mot = normaliser(motCle);
        String villeCherchee = normaliser(ville);
        return offreRepository.findAll(Sort.by(Sort.Direction.DESC, "datePublication", "id")).stream()
                .filter(o -> !o.estExpiree())
                .filter(o -> villeCherchee.isEmpty() || normaliser(o.getLocalisation()).equals(villeCherchee))
                .filter(o -> typeContrat == null || o.getTypeContrat() == typeContrat)
                .filter(o -> mot.isEmpty() || contient(o, mot))
                .map(OffreResponse::depuis)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<OffreResponse> lister() {
        return rechercher(null, null, null);
    }

    @Transactional(readOnly = true)
    public OffreResponse detail(Long id) {
        return OffreResponse.depuis(trouverOffre(id));
    }

    /** Offres du recruteur connecté (AB#17), y compris les offres expirées. */
    @Transactional(readOnly = true)
    public List<OffreResponse> mesOffres(Long recruteurId) {
        return offreRepository.findByRecruteurId(recruteurId).stream()
                .sorted(Comparator.comparing(Offre::getId).reversed())
                .map(OffreResponse::depuis)
                .toList();
    }

    /** Modification d'une offre par le recruteur qui l'a publiée (AB#17). */
    @Transactional
    public OffreResponse modifier(Long id, OffreRequest demande, Long recruteurId) {
        Offre offre = trouverOffreDuRecruteur(id, recruteurId);
        appliquer(offre, demande);
        return OffreResponse.depuis(offreRepository.save(offre));
    }

    /** Suppression d'une offre par le recruteur qui l'a publiée (AB#17), si elle n'a reçu aucune candidature. */
    @Transactional
    public void supprimer(Long id, Long recruteurId) {
        Offre offre = trouverOffreDuRecruteur(id, recruteurId);
        if (offre.getCandidatures() != null && !offre.getCandidatures().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Impossible de supprimer une offre qui a déjà reçu des candidatures");
        }
        offreRepository.delete(offre);
    }

    private void appliquer(Offre offre, OffreRequest demande) {
        offre.setTitre(demande.titre().trim());
        offre.setDescription(demande.description().trim());
        offre.setLocalisation(demande.localisation().trim());
        offre.setTypeContrat(demande.typeContrat());
        offre.setExperienceRequise(demande.experienceRequise() == null ? 0 : demande.experienceRequise());
        offre.setDateLimite(demande.dateLimite());
        offre.getCompetencesRequises().clear();
        for (String nom : demande.competences()) {
            offre.getCompetencesRequises().add(trouverOuCreerCompetence(nom.trim()));
        }
    }

    private Offre trouverOffre(Long id) {
        return offreRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Offre introuvable"));
    }

    private Offre trouverOffreDuRecruteur(Long id, Long recruteurId) {
        Offre offre = trouverOffre(id);
        if (offre.getRecruteur() == null || !offre.getRecruteur().getId().equals(recruteurId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cette offre appartient à un autre recruteur");
        }
        return offre;
    }

    private static boolean contient(Offre o, String mot) {
        return normaliser(o.getTitre()).contains(mot)
                || normaliser(o.getDescription()).contains(mot)
                || o.getCompetencesRequises().stream().anyMatch(c -> normaliser(c.getNom()).contains(mot))
                || (o.getRecruteur() != null && o.getRecruteur().getEntreprise() != null
                    && normaliser(o.getRecruteur().getEntreprise().getNom()).contains(mot));
    }

    private static String normaliser(String texte) {
        return texte == null ? "" : texte.trim().toLowerCase(Locale.ROOT);
    }

    /**
     * Tant que l'authentification JWT n'est pas en place, l'offre est rattachée
     * au recruteur indiqué, ou à défaut au recruteur de démonstration.
     */
    private Recruteur trouverRecruteur(Long recruteurId) {
        if (recruteurId != null) {
            return recruteurRepository.findById(recruteurId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Recruteur inconnu"));
        }
        return recruteurRepository.findAll().stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Aucun recruteur enregistré"));
    }

    private Competence trouverOuCreerCompetence(String nom) {
        return competenceRepository.findByNomIgnoreCase(nom)
                .orElseGet(() -> competenceRepository.save(new Competence(nom, null)));
    }
}
