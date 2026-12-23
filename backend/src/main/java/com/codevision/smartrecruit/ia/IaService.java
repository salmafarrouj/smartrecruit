package com.codevision.smartrecruit.ia;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Point d'entrée de l'IA pour le back-end (sprint 7).
 * Utilise le module IA Python s'il est configuré et joignable,
 * sinon l'analyse intégrée au back-end (même référentiel, même calcul).
 */
@Service
public class IaService {

    public static final String SOURCE_MODULE = "Module IA (Python)";
    public static final String SOURCE_INTEGREE = "Analyse intégrée (back-end)";

    private static final Logger LOG = LoggerFactory.getLogger(IaService.class);

    private final IaClient ia;

    public IaService(IaClient ia) {
        this.ia = ia;
    }

    /** AB#31 : texte et compétences d'un CV PDF. */
    public AnalyseCv analyserCv(byte[] pdf, String nomFichier) {
        if (ia.actif()) {
            try {
                IaClient.AnalyseIa r = ia.analyser(pdf, nomFichier);
                if (r != null) {
                    return new AnalyseCv(r.texte(), r.competences() == null ? List.of() : r.competences(), SOURCE_MODULE);
                }
            } catch (Exception e) {
                LOG.warn("Module IA injoignable pour l'analyse du CV, analyse intégrée utilisée : {}", e.getMessage());
            }
        }
        String texte = AnalyseurPdf.extraireTexte(pdf);
        return new AnalyseCv(texte, CompetencesReferentiel.detecter(texte), SOURCE_INTEGREE);
    }

    /** AB#32 : score de matching entre les compétences du candidat et celles de l'offre. */
    public ResultatMatching calculerMatching(Collection<String> competencesCandidat, Collection<String> competencesOffre) {
        if (ia.actif()) {
            try {
                IaClient.MatchingIa r = ia.matching(new ArrayList<>(competencesCandidat), new ArrayList<>(competencesOffre));
                if (r != null) {
                    return versNomsDeLOffre(r, competencesOffre);
                }
            } catch (Exception e) {
                LOG.warn("Module IA injoignable pour le matching, calcul intégré utilisé : {}", e.getMessage());
            }
        }
        return MatchingCalculateur.calculer(competencesCandidat, competencesOffre);
    }

    /** Le module Python renvoie des clés en minuscules : on affiche les noms saisis dans l'offre. */
    static ResultatMatching versNomsDeLOffre(IaClient.MatchingIa r, Collection<String> competencesOffre) {
        Set<String> trouvees = r.correspondantes() == null ? Set.of()
                : r.correspondantes().stream().map(CompetencesReferentiel::normaliser).collect(Collectors.toSet());
        Map<String, String> offre = new LinkedHashMap<>();
        competencesOffre.forEach(c -> offre.putIfAbsent(CompetencesReferentiel.normaliser(c), c.trim()));
        List<String> correspondantes = new ArrayList<>();
        List<String> manquantes = new ArrayList<>();
        offre.forEach((cle, nom) -> (trouvees.contains(cle) ? correspondantes : manquantes).add(nom));
        correspondantes.sort(String.CASE_INSENSITIVE_ORDER);
        manquantes.sort(String.CASE_INSENSITIVE_ORDER);
        return new ResultatMatching(r.score(), correspondantes, manquantes);
    }
}
