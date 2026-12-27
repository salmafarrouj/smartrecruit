package com.codevision.smartrecruit.service;

import com.codevision.smartrecruit.dto.CandidatureRecueResponse;
import com.codevision.smartrecruit.dto.Listes;
import com.codevision.smartrecruit.dto.MaCandidatureResponse;
import com.codevision.smartrecruit.entity.CV;
import com.codevision.smartrecruit.entity.Candidat;
import com.codevision.smartrecruit.entity.Candidature;
import com.codevision.smartrecruit.entity.Competence;
import com.codevision.smartrecruit.entity.Matching;
import com.codevision.smartrecruit.entity.Offre;
import com.codevision.smartrecruit.entity.StatutCandidature;
import com.codevision.smartrecruit.ia.IaService;
import com.codevision.smartrecruit.ia.ResultatMatching;
import com.codevision.smartrecruit.repository.CandidatRepository;
import com.codevision.smartrecruit.repository.CandidatureRepository;
import com.codevision.smartrecruit.repository.OffreRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Candidatures : postuler (AB#22), suivre ses candidatures (AB#26),
 * consulter les candidatures reçues avec le score de matching (AB#23, AB#33) et changer leur statut (AB#24).
 * Le score est recalculé quand le candidat importe un nouveau CV ou modifie les compétences de son profil.
 */
@Service
public class CandidatureService {

    private final CandidatureRepository candidatures;
    private final CandidatRepository candidats;
    private final OffreRepository offres;
    private final IaService ia;

    public CandidatureService(CandidatureRepository candidatures, CandidatRepository candidats,
                              OffreRepository offres, IaService ia) {
        this.candidatures = candidatures;
        this.candidats = candidats;
        this.offres = offres;
        this.ia = ia;
    }

    /** AB#22 : candidature avec le statut « En attente », pas de double candidature. Le score est calculé tout de suite. */
    @Transactional
    public MaCandidatureResponse postuler(Long candidatId, Long offreId, String lettreMotivation) {
        Offre offre = offres.findById(offreId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Offre introuvable"));
        if (offre.estExpiree()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La date limite de cette offre est dépassée");
        }
        if (candidatures.existsByCandidatIdAndOffreId(candidatId, offreId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Vous avez déjà postulé à cette offre");
        }
        Candidat candidat = candidats.findById(candidatId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Candidat introuvable"));

        Candidature candidature = new Candidature();
        candidature.setCandidat(candidat);
        candidature.setOffre(offre);
        candidature.setStatut(StatutCandidature.EN_ATTENTE);
        candidature.setLettreMotivation(lettreMotivation == null || lettreMotivation.isBlank() ? null : lettreMotivation.trim());
        mettreAJourMatching(candidature);
        return MaCandidatureResponse.depuis(candidatures.save(candidature));
    }

    /** AB#26 : les candidatures du candidat connecté, les plus récentes d'abord. */
    @Transactional(readOnly = true)
    public List<MaCandidatureResponse> mesCandidatures(Long candidatId) {
        return candidatures.findByCandidatId(candidatId).stream()
                .sorted(Comparator.comparing(Candidature::getId).reversed())
                .map(MaCandidatureResponse::depuis)
                .toList();
    }

    /** AB#23 : candidatures reçues pour une offre du recruteur, classées par score de matching. */
    @Transactional(readOnly = true)
    public List<CandidatureRecueResponse> candidaturesDeLOffre(Long recruteurId, Long offreId) {
        Offre offre = offres.findById(offreId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Offre introuvable"));
        verifierProprietaire(offre, recruteurId);
        return candidatures.findByOffreId(offreId).stream()
                .map(CandidatureRecueResponse::depuis)
                .sorted(Comparator.comparing(CandidatureRecueResponse::score, Comparator.nullsLast(Comparator.<Double>reverseOrder())))
                .toList();
    }

    /** AB#24 : changement de statut par le recruteur propriétaire de l'offre. */
    @Transactional
    public CandidatureRecueResponse changerStatut(Long recruteurId, Long candidatureId, StatutCandidature statut) {
        Candidature candidature = trouverPourRecruteur(recruteurId, candidatureId);
        candidature.changerStatut(statut);
        return CandidatureRecueResponse.depuis(candidatures.save(candidature));
    }

    /** CV du candidat, consultable par le recruteur de l'offre (AB#23). */
    @Transactional(readOnly = true)
    public CV cvDuCandidat(Long recruteurId, Long candidatureId) {
        CV cv = trouverPourRecruteur(recruteurId, candidatureId).getCandidat().getCv();
        if (cv == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Ce candidat n'a pas importé de CV");
        }
        return cv;
    }

    /**
     * Recalcule le score de matching de toutes les candidatures du candidat.
     * Appelé après l'import d'un CV (CvService) ou la modification des compétences du profil (ProfilService),
     * pour que le recruteur voie toujours un score à jour.
     *
     * @return le nombre de candidatures mises à jour
     */
    @Transactional
    public int recalculerScores(Long candidatId) {
        List<Candidature> liste = candidatures.findByCandidatId(candidatId);
        liste.forEach(this::mettreAJourMatching);
        candidatures.saveAll(liste);
        return liste.size();
    }

    /** Compétences du candidat = celles de son profil + celles détectées dans son CV. */
    static Set<String> competencesDuCandidat(Candidat candidat) {
        Set<String> competences = new LinkedHashSet<>();
        candidat.getCompetences().stream().map(Competence::getNom).forEach(competences::add);
        if (candidat.getCv() != null) {
            competences.addAll(Listes.depuisTexte(candidat.getCv().getCompetencesDetectees()));
        }
        return competences;
    }

    /** Calcule le score et l'enregistre dans le matching de la candidature (créé s'il n'existe pas encore). */
    private void mettreAJourMatching(Candidature candidature) {
        List<String> competencesOffre = candidature.getOffre().getCompetencesRequises().stream()
                .map(Competence::getNom).toList();
        ResultatMatching resultat = ia.calculerMatching(competencesDuCandidat(candidature.getCandidat()), competencesOffre);
        Matching matching = candidature.getMatching() != null ? candidature.getMatching() : new Matching();
        matching.setCandidature(candidature);
        matching.setScore(resultat.score());
        matching.setCompetencesCorrespondantes(Listes.versTexte(resultat.correspondantes()));
        matching.setCompetencesManquantes(Listes.versTexte(resultat.manquantes()));
        matching.setDateCalcul(LocalDateTime.now());
        candidature.setMatching(matching);
    }

    private Candidature trouverPourRecruteur(Long recruteurId, Long candidatureId) {
        Candidature candidature = candidatures.findById(candidatureId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Candidature introuvable"));
        verifierProprietaire(candidature.getOffre(), recruteurId);
        return candidature;
    }

    private static void verifierProprietaire(Offre offre, Long recruteurId) {
        if (offre.getRecruteur() == null || !offre.getRecruteur().getId().equals(recruteurId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cette offre appartient à un autre recruteur");
        }
    }
}
