package com.codevision.smartrecruit.ia;

import java.util.List;

/** Résultat de l'analyse d'un CV : texte extrait, compétences détectées et outil utilisé. */
public record AnalyseCv(String texte, List<String> competences, String source) {
}
