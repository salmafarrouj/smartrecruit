package com.codevision.smartrecruit.ia;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Tests de l'IA intégrée (sprint 7) : mêmes résultats que le module Python. */
class MatchingEtCompetencesTest {

    @Test
    void troisCompetencesSurQuatreDonnent75() {
        ResultatMatching r = MatchingCalculateur.calculer(List.of("Java", "Spring Boot", "SQL"),
                List.of("Java", "Spring Boot", "SQL", "Docker"));
        assertEquals(75.0, r.score());
        assertEquals(List.of("Java", "Spring Boot", "SQL"), r.correspondantes());
        assertEquals(List.of("Docker"), r.manquantes());
    }

    @Test
    void lesSynonymesEtLesMajusculesSontIgnores() {
        assertEquals(100.0, MatchingCalculateur.calculer(List.of(" js ", "Postgres"), List.of("JavaScript", "PostgreSQL")).score());
    }

    @Test
    void uneOffreSansCompetenceDonneZero() {
        assertEquals(0.0, MatchingCalculateur.calculer(List.of("Java"), List.of()).score());
    }

    @Test
    void leScoreEstArrondiAUnChiffreApresLaVirgule() {
        assertEquals(33.3, MatchingCalculateur.calculer(List.of("Java"), List.of("Java", "React", "Docker")).score());
    }

    @Test
    void detecterLesCompetencesDUnTexte() {
        assertEquals(List.of("Azure", "Docker", "Git", "GitHub", "Java", "MySQL", "PostgreSQL", "Spring", "Spring Boot"),
                CompetencesReferentiel.detecter("Ingénieure Java / Spring Boot. Bases : PostgreSQL, MySQL. Outils : Docker, Git, GitHub, Azure DevOps."));
    }

    @Test
    void unMotPartielNEstPasUneCompetence() {
        assertEquals(List.of("JavaScript", "MySQL"), CompetencesReferentiel.detecter("JavaScript et MySQL"));
    }

    @Test
    void sansModuleIaLeCalculIntegreEstUtilise() {
        IaService service = new IaService(new IaClient(""));
        assertEquals(50.0, service.calculerMatching(List.of("Java"), List.of("Java", "Docker")).score());
    }

    @Test
    void leResultatDuModulePythonEstAfficheAvecLesNomsDeLOffre() {
        IaClient.MatchingIa python = new IaClient.MatchingIa(50.0, List.of("spring boot"), List.of("docker"));
        ResultatMatching r = IaService.versNomsDeLOffre(python, List.of("Spring Boot", "Docker"));
        assertEquals(List.of("Spring Boot"), r.correspondantes());
        assertEquals(List.of("Docker"), r.manquantes());
        assertEquals(50.0, r.score());
    }
}
