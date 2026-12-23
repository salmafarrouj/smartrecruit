"""Tests de la détection des compétences dans le texte d'un CV (sprint 7)."""
from competences import detecter_competences, normaliser_competence


def test_detecte_les_competences_du_texte():
    texte = "Ingénieure Java / Spring Boot. Bases : PostgreSQL, MySQL. Outils : Docker, Git, GitHub, Azure DevOps."
    assert detecter_competences(texte) == [
        "Azure", "Docker", "Git", "GitHub", "Java", "MySQL", "PostgreSQL", "Spring", "Spring Boot"]


def test_un_mot_partiel_n_est_pas_une_competence():
    # « java » ne doit pas être trouvé dans « javascript », ni « sql » dans « mysql »
    assert detecter_competences("JavaScript et MySQL") == ["JavaScript", "MySQL"]


def test_les_synonymes_sont_reconnus():
    assert detecter_competences("React.js, NodeJS, k8s") == ["Kubernetes", "Node.js", "React"]
    assert normaliser_competence(" JS ") == "javascript"
    assert normaliser_competence("Postgres") == "postgresql"


def test_texte_vide():
    assert detecter_competences("") == []
