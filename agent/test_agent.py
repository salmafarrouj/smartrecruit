"""Tests de l'agent SmartRecruit (sans réseau : Azure Boards et le modèle sont simulés)."""
import importlib
import json
import subprocess
import sys
from pathlib import Path

import pytest

DOSSIER = Path(__file__).resolve().parent
sys.path.insert(0, str(DOSSIER))

from modele_ia import extraire_json  # noqa: E402
from azure_boards import _texte  # noqa: E402


@pytest.fixture
def agent(tmp_path, monkeypatch):
    """Agent qui travaille dans un petit dépôt Git temporaire."""
    (tmp_path / "frontend/src/components").mkdir(parents=True)
    (tmp_path / "frontend/src/components/Carte.jsx").write_text("const a = 1\nconst b = 2\n", encoding="utf-8")
    (tmp_path / "backend/src/main/resources").mkdir(parents=True)
    (tmp_path / "backend/src/main/resources/application.properties").write_text("x=1\n", encoding="utf-8")
    subprocess.run(["git", "init", "-q"], cwd=tmp_path, check=True)
    subprocess.run(["git", "add", "."], cwd=tmp_path, check=True)
    monkeypatch.setenv("AGENT_RACINE", str(tmp_path))
    monkeypatch.setenv("AGENT_SANS_VERIFICATIONS", "1")
    import agent as module
    return importlib.reload(module)


def test_chemins_autorises(agent):
    assert agent.chemin_autorise("frontend/src/components/OffreCard.jsx")
    assert agent.chemin_autorise("backend/src/main/java/com/codevision/smartrecruit/service/OffreService.java")
    assert agent.chemin_autorise("ia-module/matching.py")
    assert agent.chemin_autorise("docs/agent.md")


@pytest.mark.parametrize("chemin", [
    ".github/workflows/ci.yml", "azure-pipelines.yml", "backend/pom.xml", "frontend/package.json",
    "backend/src/main/resources/application.properties", "frontend/src/../../.env", "/etc/passwd",
    "ia-module/venv/lib/x.py", "frontend\\src\\a.jsx", "frontend/src/image.png", "",
])
def test_chemins_refuses(agent, chemin):
    assert not agent.chemin_autorise(chemin)


def test_appliquer_modification_et_nouveau_fichier(agent, tmp_path):
    modifies, erreurs = agent.appliquer({
        "modifications": [{"fichier": "frontend/src/components/Carte.jsx", "rechercher": "const b = 2", "remplacer": "const b = 3"}],
        "fichiers_complets": [{"fichier": "frontend/src/components/Nouveau.jsx", "contenu": "export default 1\n"}],
    })
    assert erreurs == []
    assert modifies == ["frontend/src/components/Carte.jsx", "frontend/src/components/Nouveau.jsx"]
    assert "const b = 3" in (tmp_path / "frontend/src/components/Carte.jsx").read_text()


def test_appliquer_refuse_texte_absent_ou_fichier_interdit(agent, tmp_path):
    modifies, erreurs = agent.appliquer({"modifications": [
        {"fichier": "frontend/src/components/Carte.jsx", "rechercher": "introuvable", "remplacer": "x"},
        {"fichier": "backend/src/main/resources/application.properties", "rechercher": "x=1", "remplacer": "x=2"},
    ], "fichiers_complets": [{"fichier": "frontend/src/components/Carte.jsx", "contenu": "écrasé"}]})
    assert modifies == []
    assert len(erreurs) == 3
    assert (tmp_path / "backend/src/main/resources/application.properties").read_text() == "x=1\n"
    assert (tmp_path / "frontend/src/components/Carte.jsx").read_text() == "const a = 1\nconst b = 2\n"


def test_budget_des_fichiers(agent, tmp_path):
    (tmp_path / "frontend/src/components/Gros.jsx").write_text("x" * 5000, encoding="utf-8")
    texte = agent.assembler(["frontend/src/components/Gros.jsx"], 2000)
    assert "tronqué : 3000 caractères" in texte


def test_parties_touchees(agent):
    assert agent.parties_touchees(["frontend/src/a.jsx", "ia-module/app.py"]) == ["frontend", "ia"]
    assert agent.parties_touchees(["docs/agent.md"]) == []


def test_extraire_json_et_html():
    assert extraire_json('```json\n{"a": 1}\n```') == {"a": 1}
    assert extraire_json('Voici : {"a": 2} fin') == {"a": 2}
    assert _texte("<div>Bonjour&nbsp;<b>équipe</b></div><ul><li>un</li><li>deux</li></ul>") == "Bonjour\xa0équipe\n- un\n- deux"


def test_parcours_complet_avec_correction(agent, tmp_path, monkeypatch):
    """Le modèle se trompe d'abord (texte introuvable), puis corrige : la pull request est préparée."""
    us = tmp_path / "us.json"
    us.write_text(json.dumps({"id": 40, "titre": "Changer b", "description": "b doit valoir 3", "criteres": "",
                              "etat": "To Do"}), encoding="utf-8")
    reponses = tmp_path / "reponses.json"
    reponses.write_text(json.dumps([
        {"comprehension": "Changer b", "plan": ["Modifier Carte.jsx"], "fichiers_a_lire": ["frontend/src/components/Carte.jsx", "pom.xml"]},
        {"resume": "essai", "modifications": [{"fichier": "frontend/src/components/Carte.jsx", "rechercher": "const b=2", "remplacer": "const b = 3"}]},
        {"resume": "b vaut 3", "modifications": [{"fichier": "frontend/src/components/Carte.jsx", "rechercher": "const b = 2", "remplacer": "const b = 3"}]},
    ]), encoding="utf-8")
    monkeypatch.setenv("AGENT_REPONSES_SIMULEES", str(reponses))
    sortie = tmp_path / "sortie"
    code = agent.main(["developper", "--id", "40", "--sortie", str(sortie), "--hors-ligne", "--user-story", str(us)])
    assert code == 0
    resultat = json.loads((sortie / "resultat.json").read_text())
    assert resultat["succes"] and resultat["fichiers"] == ["frontend/src/components/Carte.jsx"]
    assert (sortie / "commit.txt").read_text().startswith("feat(agent): Changer b AB#40")
    pr = (sortie / "pr.md").read_text()
    assert "AB#40" in pr and "`frontend/src/components/Carte.jsx`" in pr


def test_echec_si_aucune_modification(agent, tmp_path, monkeypatch):
    us = tmp_path / "us.json"
    us.write_text(json.dumps({"id": 41, "titre": "Rien", "description": "", "criteres": "", "etat": "To Do"}), encoding="utf-8")
    reponses = tmp_path / "reponses.json"
    vide = {"resume": "", "modifications": []}
    reponses.write_text(json.dumps([{"plan": [], "fichiers_a_lire": []}, vide, vide, vide]), encoding="utf-8")
    monkeypatch.setenv("AGENT_REPONSES_SIMULEES", str(reponses))
    code = agent.main(["developper", "--id", "41", "--sortie", str(tmp_path / "s"), "--hors-ligne", "--user-story", str(us)])
    assert code == 1


def test_refuse_une_user_story_terminee(agent, tmp_path):
    us = tmp_path / "us.json"
    us.write_text(json.dumps({"id": 5, "titre": "Fini", "description": "", "criteres": "", "etat": "Done"}), encoding="utf-8")
    code = agent.main(["developper", "--id", "5", "--sortie", str(tmp_path / "s"), "--hors-ligne", "--user-story", str(us)])
    assert code == 1
