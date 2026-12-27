package com.codevision.smartrecruit.service;

import com.codevision.smartrecruit.dto.CvResponse;
import com.codevision.smartrecruit.dto.Listes;
import com.codevision.smartrecruit.entity.CV;
import com.codevision.smartrecruit.entity.Candidat;
import com.codevision.smartrecruit.ia.AnalyseCv;
import com.codevision.smartrecruit.ia.IaService;
import com.codevision.smartrecruit.repository.CVRepository;
import com.codevision.smartrecruit.repository.CandidatRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/** Import du CV PDF du candidat (AB#21) et analyse par l'IA (AB#31). */
@Service
public class CvService {

    public static final long TAILLE_MAX = 5L * 1024 * 1024; // 5 Mo

    private final CVRepository cvs;
    private final CandidatRepository candidats;
    private final IaService ia;
    private final CandidatureService candidatures;

    public CvService(CVRepository cvs, CandidatRepository candidats, IaService ia, CandidatureService candidatures) {
        this.cvs = cvs;
        this.candidats = candidats;
        this.ia = ia;
        this.candidatures = candidatures;
    }

    @Transactional
    public CvResponse importer(Long candidatId, String nomFichier, byte[] contenu) {
        verifierPdf(nomFichier, contenu);
        Candidat candidat = candidats.findById(candidatId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Candidat introuvable"));

        AnalyseCv analyse = ia.analyserCv(contenu, nomFichier);

        // Un seul CV par candidat : un nouvel import remplace l'ancien
        CV cv = cvs.findByCandidatId(candidatId).orElseGet(CV::new);
        cv.setCandidat(candidat);
        cv.setNomFichier(nomFichier);
        cv.setTaille((long) contenu.length);
        cv.setContenu(contenu);
        cv.setTexteExtrait(analyse.texte());
        cv.setCompetencesDetectees(Listes.versTexte(analyse.competences()));
        cv.setSourceAnalyse(analyse.source());
        candidat.setCv(cv);
        CV enregistre = cvs.save(cv);
        // Les compétences ont changé : le score des candidatures déjà envoyées est mis à jour
        candidatures.recalculerScores(candidatId);
        return CvResponse.depuis(enregistre);
    }

    @Transactional(readOnly = true)
    public CvResponse lire(Long candidatId) {
        return cvs.findByCandidatId(candidatId).map(CvResponse::depuis)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Aucun CV importé"));
    }

    @Transactional(readOnly = true)
    public CV fichier(Long candidatId) {
        return cvs.findByCandidatId(candidatId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Aucun CV importé"));
    }

    /** Refuse tout ce qui n'est pas un PDF de 5 Mo maximum. */
    static void verifierPdf(String nomFichier, byte[] contenu) {
        if (contenu == null || contenu.length == 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le fichier est vide");
        }
        if (contenu.length > TAILLE_MAX) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Le fichier ne doit pas dépasser 5 Mo");
        }
        boolean signaturePdf = contenu.length >= 4
                && new String(Arrays.copyOf(contenu, 4), StandardCharsets.US_ASCII).equals("%PDF");
        if (nomFichier == null || !nomFichier.toLowerCase().endsWith(".pdf") || !signaturePdf) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Seuls les fichiers PDF sont acceptés");
        }
    }
}
