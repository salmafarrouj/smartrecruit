package com.codevision.smartrecruit.service;

import com.codevision.smartrecruit.dto.OffreRequest;
import com.codevision.smartrecruit.dto.OffreResponse;
import com.codevision.smartrecruit.entity.Competence;
import com.codevision.smartrecruit.entity.Offre;
import com.codevision.smartrecruit.entity.Recruteur;
import com.codevision.smartrecruit.repository.CompetenceRepository;
import com.codevision.smartrecruit.repository.OffreRepository;
import com.codevision.smartrecruit.repository.RecruteurRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/** Gestion des offres d'emploi (user story AB#16 : le recruteur publie une offre). */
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
        offre.setTitre(demande.titre().trim());
        offre.setDescription(demande.description().trim());
        offre.setLocalisation(demande.localisation().trim());
        offre.setTypeContrat(demande.typeContrat());
        offre.setExperienceRequise(demande.experienceRequise() == null ? 0 : demande.experienceRequise());
        offre.setDateLimite(demande.dateLimite());
        offre.setRecruteur(trouverRecruteur(recruteurId));

        for (String nom : demande.competences()) {
            offre.getCompetencesRequises().add(trouverOuCreerCompetence(nom.trim()));
        }
        return OffreResponse.depuis(offreRepository.save(offre));
    }

    @Transactional(readOnly = true)
    public List<OffreResponse> lister() {
        return offreRepository.findAll(Sort.by(Sort.Direction.DESC, "datePublication", "id"))
                .stream().map(OffreResponse::depuis).toList();
    }

    @Transactional(readOnly = true)
    public OffreResponse detail(Long id) {
        return offreRepository.findById(id).map(OffreResponse::depuis)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Offre introuvable"));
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
