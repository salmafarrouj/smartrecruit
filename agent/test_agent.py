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


# ------------------------------------------------- client HTTP (serveur local simulé)
import http.server  # noqa: E402
import threading  # noqa: E402

import modele_ia  # noqa: E402
from modele_ia import ErreurModele, ModeleIA  # noqa: E402


@pytest.fixture(autouse=True)
def sans_attente(monkeypatch):
    """Les tests ne patientent pas entre deux essais."""
    monkeypatch.setattr(modele_ia.time, "sleep", lambda s: None)
    monkeypatch.delenv("AGENT_MODELES_SECOURS", raising=False)


def _serveur(reponses):
    """Petit serveur HTTP local qui renvoie les réponses données, dans l'ordre.
    Une réponse (code, corps, délai) attend « délai » secondes avant de répondre."""
    recues = []

    class Gestion(http.server.BaseHTTPRequestHandler):
        def do_POST(self):
            recues.append(json.loads(self.rfile.read(int(self.headers["Content-Length"]))))
            code, corps, *delai = reponses.pop(0)
            if delai:
                threading.Event().wait(delai[0])   # time.sleep est neutralisé par la fixture
            try:
                self.send_response(code)
                self.send_header("Content-Type", "application/json")
                self.end_headers()
                self.wfile.write(corps.encode())
            except OSError:
                pass

        def log_message(self, *args):
            pass

    serveur = http.server.ThreadingHTTPServer(("127.0.0.1", 0), Gestion)
    threading.Thread(target=serveur.serve_forever, daemon=True).start()
    return f"http://127.0.0.1:{serveur.server_port}/chat/completions", recues, serveur


def _choix(contenu):
    return json.dumps({"choices": [{"message": {"content": contenu}}]})


def test_client_renvoie_le_json_du_modele():
    url, recues, serveur = _serveur([(200, _choix('{"plan": ["a"]}'))])
    try:
        modele = ModeleIA(modele="gemini-test", cle="cle-test", url=url)
        assert modele.demander_json("sys", "util") == {"plan": ["a"]}
        assert recues[0]["model"] == "gemini-test"
        assert recues[0]["response_format"] == {"type": "json_object"}
        assert recues[0]["reasoning_effort"] == "low"
    finally:
        serveur.shutdown()


def test_client_reessaie_sans_les_options_refusees():
    url, recues, serveur = _serveur([
        (400, '{"error": {"message": "response_format not supported"}}'),
        (400, '[{"error": {"status": "INVALID_ARGUMENT", "message": "reasoning_effort is not supported"}}]'),
        (200, _choix('{"ok": true}')),
    ])
    try:
        assert ModeleIA(modele="m", cle="c", url=url).demander_json("s", "u") == {"ok": True}
        assert "response_format" not in recues[2] and "reasoning_effort" not in recues[2]
    finally:
        serveur.shutdown()


def test_client_passe_au_modele_de_secours_si_surcharge():
    surcharge = (503, '[{"error": {"code": 503, "status": "UNAVAILABLE", "message": "The model is overloaded."}}]')
    url, recues, serveur = _serveur([surcharge, surcharge, surcharge, (200, _choix('{"ok": 1}'))])
    try:
        modele = ModeleIA(modele="gemini-flash-latest", cle="c", url=url)
        assert modele.demander_json("s", "u") == {"ok": 1}
        assert [r["model"] for r in recues] == ["gemini-flash-latest"] * 3 + ["gemini-flash-lite-latest"]
        assert modele.modele == "gemini-flash-lite-latest"
    finally:
        serveur.shutdown()


def test_client_reessaie_si_pas_de_reponse(monkeypatch):
    monkeypatch.setattr(modele_ia, "DELAI_REPONSE", 0.5)
    url, recues, serveur = _serveur([(200, _choix('{"tard": 1}'), 2), (200, _choix('{"ok": 2}'))])
    try:
        assert ModeleIA(modele="m", cle="c", url=url).demander_json("s", "u") == {"ok": 2}
        assert len(recues) == 2
    finally:
        serveur.shutdown()


def test_client_modele_introuvable_passe_directement_au_secours():
    url, recues, serveur = _serveur([(404, '{"error": {"message": "model not found"}}'), (200, _choix('{"ok": 3}'))])
    try:
        assert ModeleIA(modele="inconnu", cle="c", url=url).demander_json("s", "u") == {"ok": 3}
        assert [r["model"] for r in recues] == ["inconnu", "gemini-flash-lite-latest"]
    finally:
        serveur.shutdown()


def test_client_message_clair_si_aucun_modele_ne_repond():
    url, _, serveur = _serveur([(200, "")] * 6)
    try:
        with pytest.raises(ErreurModele, match="Aucun modèle n'a répondu"):
            ModeleIA(modele="m", cle="c", url=url).demander_json("s", "u")
    finally:
        serveur.shutdown()


def test_client_exige_une_cle(monkeypatch):
    monkeypatch.delenv("AGENT_REPONSES_SIMULEES", raising=False)
    with pytest.raises(ErreurModele, match="GEMINI_API_KEY"):
        ModeleIA(modele="m", cle="").demander_json("s", "u")
