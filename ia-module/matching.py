"""Calcul du score de matching entre les compétences d'un candidat et celles d'une offre.

Exemple : l'offre demande 4 compétences, le candidat en a 3 -> score = 75 %.
Les synonymes sont regroupés (JS = JavaScript, Postgres = PostgreSQL…).
Le score est une aide à la décision, pas une décision automatique.
"""
from competences import normaliser_competence


def normaliser(competences):
    """Clés de comparaison des compétences (minuscules, synonymes regroupés)."""
    return {normaliser_competence(c) for c in competences if c and c.strip()}


def calculer_score(competences_cv, competences_offre):
    cv = normaliser(competences_cv)
    offre = normaliser(competences_offre)

    if not offre:
        return {"score": 0.0, "correspondantes": [], "manquantes": []}

    correspondantes = sorted(offre & cv)
    manquantes = sorted(offre - cv)
    score = round(len(correspondantes) / len(offre) * 100, 1)

    return {"score": score, "correspondantes": correspondantes, "manquantes": manquantes}


if __name__ == "__main__":
    print(calculer_score(["Java", "Spring Boot", "SQL", "Git"],
                         ["Java", "Spring Boot", "SQL", "Docker"]))
