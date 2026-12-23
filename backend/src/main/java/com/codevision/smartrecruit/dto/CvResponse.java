package com.codevision.smartrecruit.dto;

import com.codevision.smartrecruit.entity.CV;

import java.time.LocalDateTime;
import java.util.List;

/** Informations sur le CV du candidat (sans le contenu du fichier). */
public record CvResponse(String nomFichier, Long taille, LocalDateTime dateImport,
                         List<String> competencesDetectees, String sourceAnalyse) {

    public static CvResponse depuis(CV cv) {
        return new CvResponse(cv.getNomFichier(), cv.getTaille(), cv.getDateImport(),
                Listes.depuisTexte(cv.getCompetencesDetectees()), cv.getSourceAnalyse());
    }
}
