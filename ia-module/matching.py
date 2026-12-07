"""Calcul simple du score de matching entre les compétences d'un CV et celles d'une offre.

Exemple : l'offre demande 4 compétences, le candidat en a 3 -> score = 75 %.
Le score est une aide à la décision, pas une décision automatique.
"""


def normaliser(competences):
    """Met les compétences en minuscules et retire les espaces inutiles."""
    return {c.strip().lower() for c in competences if c and c.strip()}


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
