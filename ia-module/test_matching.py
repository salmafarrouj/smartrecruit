"""Tests du calcul de matching, exécutés automatiquement par la CI (pytest)."""
from matching import calculer_score


def test_trois_competences_sur_quatre_donne_75():
    resultat = calculer_score(["Java", "Spring Boot", "SQL"],
                              ["Java", "Spring Boot", "SQL", "Docker"])
    assert resultat["score"] == 75.0
    assert resultat["manquantes"] == ["docker"]


def test_majuscules_et_espaces_ignores():
    resultat = calculer_score(["  JAVA "], ["java"])
    assert resultat["score"] == 100.0


def test_offre_sans_competence_donne_zero():
    assert calculer_score(["Java"], [])["score"] == 0.0


def test_aucune_competence_correspondante():
    resultat = calculer_score(["Python"], ["Java", "React"])
    assert resultat["score"] == 0.0
    assert resultat["correspondantes"] == []


def test_les_synonymes_comptent_comme_la_meme_competence():
    resultat = calculer_score(["JS", "Postgres"], ["JavaScript", "PostgreSQL"])
    assert resultat["score"] == 100.0
