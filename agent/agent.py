"""Agent SmartRecruit : d'une user story Azure Boards à une pull request.

Étapes (commande « developper ») :
  1. lire la user story dans Azure Boards et la passer à l'état « Doing » ;
  2. demander au modèle d'IA un plan et la liste des fichiers à lire ;
  3. lui envoyer ces fichiers et appliquer les modifications qu'il propose ;
  4. lancer les vérifications (tests, lint, build) des parties modifiées ;
  5. en cas d'échec, renvoyer l'erreur au modèle pour qu'il corrige (2 fois au plus) ;
  6. écrire le message de commit et la description de la pull request.
Le workflow .github/workflows/agent.yml crée ensuite la branche et la pull request.
Un humain relit et fusionne : le pipeline Azure déploie alors automatiquement.
"""
import argparse
import json
import os
import posixpath
import subprocess
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

from azure_boards import AzureBoards, ErreurBoards  # noqa: E402
from modele_ia import ErreurModele, ModeleIA, TropLong  # noqa: E402

RACINE = Path(os.environ.get("AGENT_RACINE", Path(__file__).resolve().parent.parent))
CONTEXTE = (Path(__file__).resolve().parent / "contexte.md").read_text(encoding="utf-8")

DOSSIERS_AUTORISES = ("backend/src/", "frontend/src/", "ia-module/", "docs/")
EXTENSIONS_AUTORISEES = {".java", ".jsx", ".js", ".css", ".py", ".md"}
FICHIERS_INTERDITS = {"application.properties", "pom.xml", "package.json", "package-lock.json",
                      "requirements.txt", "Dockerfile", ".env"}
MAX_FICHIERS = 8
BUDGET = int(os.environ.get("AGENT_BUDGET_CARACTERES", "60000"))
CORRECTIONS = int(os.environ.get("AGENT_CORRECTIONS", "2"))

SYSTEME = f"""Tu es l'agent de développement de l'équipe CodeVision sur le projet SmartRecruit.
Tu reçois une user story d'Azure Boards et tu écris le code qui la réalise, comme un développeur
rigoureux de l'équipe. Tu réponds UNIQUEMENT avec un objet JSON valide.

{CONTEXTE}"""

FORMAT_CODE = """Réponds avec ce JSON :
{
  "resume": "ce que tu as changé, en 2 à 4 phrases",
  "modifications": [
    {"fichier": "chemin", "rechercher": "texte exact à remplacer", "remplacer": "nouveau texte"}
  ],
  "fichiers_complets": [
    {"fichier": "chemin d'un NOUVEAU fichier", "contenu": "contenu complet"}
  ]
}
Règles :
- « rechercher » doit être copié À L'IDENTIQUE depuis le fichier fourni (espaces et indentation compris)
  et n'apparaître qu'une seule fois : prends quelques lignes complètes autour de l'endroit à changer.
- Pour un fichier existant, utilise « modifications », jamais « fichiers_complets ».
- Ne modifie que des fichiers sous backend/src, frontend/src, ia-module ou docs.
- Garde le code compilable, le lint propre et les tests existants verts ; ajoute un test JUnit si tu ajoutes
  de la logique métier côté back-end."""


# ---------------------------------------------------------------- utilitaires
def chemin_autorise(chemin):
    """Vrai si l'agent a le droit d'écrire ce fichier."""
    if not chemin or "\\" in chemin or chemin.startswith("/"):
        return False
    propre = posixpath.normpath(chemin)
    if propre != chemin or propre.startswith("..") or "/../" in f"/{propre}/":
        return False
    if not propre.startswith(DOSSIERS_AUTORISES):
        return False
    if propre.startswith("ia-module/") and propre.count("/") != 1:
        return False
    nom = posixpath.basename(propre)
    if nom in FICHIERS_INTERDITS or nom.startswith("application"):
        return False
    return posixpath.splitext(nom)[1] in EXTENSIONS_AUTORISEES


def fichiers_du_projet():
    """Liste des fichiers modifiables, présentée de façon compacte par dossier."""
    sortie = subprocess.run(["git", "ls-files"], cwd=RACINE, capture_output=True, text=True, check=True).stdout
    par_dossier = {}
    for chemin in sortie.splitlines():
        if chemin_autorise(chemin):
            dossier, nom = posixpath.split(chemin)
            par_dossier.setdefault(dossier, []).append(nom)
    return "\n".join(f"{d}/: {', '.join(sorted(n))}" for d, n in sorted(par_dossier.items()))


def assembler(chemins, budget):
    """Contenu des fichiers à montrer au modèle, sans dépasser le budget de caractères."""
    morceaux, reste = [], budget
    for chemin in chemins:
        fichier = RACINE / chemin
        if not fichier.is_file():
            continue
        texte = fichier.read_text(encoding="utf-8")
        if len(texte) > reste:
            if reste < 1500:
                morceaux.append(f"=== {chemin} === (non montré : budget dépassé)")
                continue
            texte = texte[:reste] + f"\n... [fichier tronqué : {len(texte) - reste} caractères non montrés]"
        morceaux.append(f"=== {chemin} ===\n{texte}")
        reste -= len(texte)
    return "\n\n".join(morceaux)


def appliquer(reponse):
    """Applique les modifications proposées. Renvoie (fichiers modifiés, erreurs)."""
    modifies, erreurs = [], []
    for mod in reponse.get("modifications") or []:
        chemin = mod.get("fichier", "")
        if not chemin_autorise(chemin):
            erreurs.append(f"{chemin} : fichier non autorisé pour l'agent.")
            continue
        fichier = RACINE / chemin
        if not fichier.is_file():
            erreurs.append(f"{chemin} : fichier introuvable (utilise « fichiers_complets » pour un nouveau fichier).")
            continue
        texte = fichier.read_text(encoding="utf-8")
        cherche, remplace = mod.get("rechercher", ""), mod.get("remplacer", "")
        nombre = texte.count(cherche) if cherche else 0
        if nombre != 1:
            erreurs.append(f"{chemin} : le texte à rechercher apparaît {nombre} fois (il doit apparaître exactement 1 fois) :\n{cherche[:300]}")
            continue
        fichier.write_text(texte.replace(cherche, remplace, 1), encoding="utf-8")
        if chemin not in modifies:
            modifies.append(chemin)
    for nouveau in reponse.get("fichiers_complets") or []:
        chemin = nouveau.get("fichier", "")
        if not chemin_autorise(chemin):
            erreurs.append(f"{chemin} : fichier non autorisé pour l'agent.")
            continue
        fichier = RACINE / chemin
        if fichier.exists():
            erreurs.append(f"{chemin} : ce fichier existe déjà, utilise « modifications ».")
            continue
        fichier.parent.mkdir(parents=True, exist_ok=True)
        fichier.write_text(nouveau.get("contenu", ""), encoding="utf-8")
        modifies.append(chemin)
    return modifies, erreurs


VERIFICATIONS = {
    "backend": ("Back-end : tests JUnit", "backend", [["mvn", "-B", "-q", "test"]]),
    "frontend": ("Front-end : lint et build", "frontend", [["npm", "run", "lint"], ["npm", "run", "build"]]),
    "ia": ("Module IA : tests pytest", "ia-module", [["python", "-m", "pytest", "-q"]]),
}
_preparees = set()


def parties_touchees(fichiers):
    parties = []
    for cle, prefixe in (("backend", "backend/"), ("frontend", "frontend/"), ("ia", "ia-module/")):
        if any(f.startswith(prefixe) for f in fichiers):
            parties.append(cle)
    return parties


def verifier(fichiers):
    """Lance les vérifications des parties modifiées. Renvoie (résultats, journal de la 1re erreur)."""
    if os.environ.get("AGENT_SANS_VERIFICATIONS") == "1":
        return [], ""
    resultats, journal = [], ""
    for cle in parties_touchees(fichiers):
        nom, dossier, commandes = VERIFICATIONS[cle]
        if cle not in _preparees:
            if cle == "frontend" and not (RACINE / "frontend/node_modules").exists():
                subprocess.run(["npm", "ci", "--no-audit", "--no-fund"], cwd=RACINE / dossier, check=False)
            if cle == "ia":
                subprocess.run([sys.executable, "-m", "pip", "install", "-q", "-r", "requirements.txt", "pytest", "httpx"],
                               cwd=RACINE / dossier, check=False)
            _preparees.add(cle)
        ok = True
        for commande in commandes:
            if commande[0] == "python":
                commande = [sys.executable] + commande[1:]
            try:
                res = subprocess.run(commande, cwd=RACINE / dossier, capture_output=True, text=True, timeout=1200)
                code, sortie = res.returncode, res.stdout + res.stderr
            except subprocess.TimeoutExpired:
                code, sortie = 1, "Délai dépassé (20 minutes)."
            if code != 0:
                ok = False
                if not journal:
                    journal = f"Échec de « {' '.join(commande)} » dans {dossier} :\n{sortie[-3500:]}"
                break
        resultats.append({"nom": nom, "ok": ok})
    return resultats, journal


def lien_du_run():
    serveur, depot, run = (os.environ.get(k) for k in ("GITHUB_SERVER_URL", "GITHUB_REPOSITORY", "GITHUB_RUN_ID"))
    return f"{serveur}/{depot}/actions/runs/{run}" if serveur and depot and run else ""


def sortie_github(cle, valeur):
    fichier = os.environ.get("GITHUB_OUTPUT")
    if fichier:
        with open(fichier, "a", encoding="utf-8") as f:
            f.write(f"{cle}={valeur}\n")
    print(f"{cle}={valeur}")


def texte_user_story(us):
    morceaux = [f"# User story AB#{us['id']} : {us['titre']}"]
    if us["description"]:
        morceaux.append(f"## Description\n{us['description']}")
    if us["criteres"]:
        morceaux.append(f"## Critères d'acceptation\n{us['criteres']}")
    return "\n\n".join(morceaux)


# -------------------------------------------------------------- commandes
def selection(args):
    if args.id:
        sortie_github("id", int(args.id))
        return 0
    try:
        identifiant = AzureBoards().prochaine_user_story(tag=args.tag)
    except ErreurBoards as err:
        print(f"::warning::{err}")
        identifiant = None
    if identifiant is None:
        print(f"Aucune user story à l'état « To Do » avec le tag « {args.tag} ».")
    sortie_github("id", identifiant or "")
    return 0


def developper(args):
    sortie = Path(args.sortie)
    sortie.mkdir(parents=True, exist_ok=True)
    boards = None if args.hors_ligne else AzureBoards()
    modele = ModeleIA(modele=args.modele)

    # 1. Lire la user story
    if boards:
        us = boards.lire(args.id)
    else:
        us = json.loads(Path(args.user_story).read_text(encoding="utf-8"))
    if us.get("etat") == "Done":
        raise ErreurAgent(f"La user story AB#{us['id']} est déjà terminée (Done).")
    print(f"User story AB#{us['id']} : {us['titre']}")
    if boards:
        boards.changer_etat(us["id"], "Doing")
        lien = lien_du_run()
        boards.commenter(us["id"], "🤖 <b>Agent SmartRecruit</b> : développement démarré."
                         + (f' <a href="{lien}">Suivre le travail</a>' if lien else ""))
    histoire = texte_user_story(us)

    # 2. Plan
    plan = modele.demander_json(SYSTEME, f"""{histoire}

# Fichiers du projet
{fichiers_du_projet()}

Analyse la user story et prépare le travail. Réponds avec ce JSON :
{{"comprehension": "ce que l'utilisateur veut, en 1 ou 2 phrases",
  "plan": ["étape 1", "étape 2"],
  "fichiers_a_lire": ["chemins des fichiers existants à lire ou modifier ({MAX_FICHIERS} au plus, les plus importants d'abord)"]}}""")
    a_lire = [c for c in plan.get("fichiers_a_lire", []) if chemin_autorise(c) and (RACINE / c).is_file()][:MAX_FICHIERS]
    print("Plan :", *plan.get("plan", []), sep="\n - ")
    print("Fichiers lus :", ", ".join(a_lire) or "aucun")

    # 3. Code
    def demander_code(budget):
        return modele.demander_json(SYSTEME, f"""{histoire}

# Plan retenu
{json.dumps(plan.get("plan", []), ensure_ascii=False)}

# Contenu des fichiers
{assembler(a_lire, budget)}

{FORMAT_CODE}""")

    try:
        reponse = demander_code(BUDGET)
    except TropLong:
        reponse = demander_code(int(BUDGET * 0.6))
    resume = reponse.get("resume", "")
    modifies, erreurs = appliquer(reponse)

    # 4-5. Vérifier et corriger
    resultats, journal = verifier(modifies) if modifies else ([], "")
    tentative = 0
    while (erreurs or journal or not modifies) and tentative < CORRECTIONS:
        tentative += 1
        probleme = "\n\n".join(filter(None, [
            "Aucune modification n'a été appliquée." if not modifies else "",
            "Modifications refusées :\n" + "\n".join(erreurs) if erreurs else "",
            journal,
        ]))
        print(f"Correction {tentative} :\n{probleme[:1500]}")
        montrer = list(dict.fromkeys(modifies + a_lire))
        try:
            correction = modele.demander_json(SYSTEME, f"""{histoire}

# Problème à corriger (ton travail précédent)
{probleme}

# Contenu ACTUEL des fichiers (tes modifications réussies sont déjà appliquées)
{assembler(montrer, BUDGET)}

{FORMAT_CODE}""")
        except TropLong:
            break
        resume = correction.get("resume") or resume
        nouveaux, erreurs = appliquer(correction)
        modifies += [f for f in nouveaux if f not in modifies]
        resultats, journal = verifier(modifies) if modifies else ([], "")

    if not modifies:
        raise ErreurAgent("Le modèle n'a produit aucune modification applicable.\n" + "\n".join(erreurs))

    succes = not journal and all(r["ok"] for r in resultats)
    titre_court = us["titre"] if len(us["titre"]) <= 60 else us["titre"][:57] + "..."

    # 6. Fichiers pour le workflow
    (sortie / "fichiers.txt").write_text("\n".join(modifies) + "\n", encoding="utf-8")
    (sortie / "commit.txt").write_text(
        f"feat(agent): {titre_court} AB#{us['id']}\n\n{resume}\n\nGénéré par l'agent SmartRecruit ({modele.modele}).\n",
        encoding="utf-8")
    (sortie / "titre.txt").write_text(f"🤖 AB#{us['id']} : {titre_court}", encoding="utf-8")
    lignes_verif = "\n".join(f"| {r['nom']} | {'✅ réussi' if r['ok'] else '❌ échec'} |" for r in resultats) \
        or "| Aucune (documentation uniquement) | – |"
    lien = lien_du_run()
    (sortie / "pr.md").write_text(f"""## 🤖 Proposition de l'agent SmartRecruit

**User story :** AB#{us['id']} – {us['titre']}

### Compréhension
{plan.get("comprehension", "")}

### Plan
{chr(10).join(f"{i}. {e}" for i, e in enumerate(plan.get("plan", []), 1))}

### Changements
{resume}

**Fichiers modifiés :**
{chr(10).join(f"- `{f}`" for f in modifies)}

### Vérifications faites par l'agent
| Vérification | Résultat |
|---|---|
{lignes_verif}
{"" if succes else chr(10) + "> ⚠️ Les vérifications ne passent pas : pull request ouverte en brouillon, à corriger par l'équipe." + chr(10)}
### À faire par l'équipe avant la fusion
- [ ] Relire le code proposé
- [ ] Vérifier les critères d'acceptation
- [ ] Fusionner dans `develop`, puis `develop` → `main` pour déployer sur Azure

<sub>Modèle : {modele.modele} · {modele.appels} appel(s) au modèle{f" · [journal du run]({lien})" if lien else ""}</sub>

AB#{us['id']}
""", encoding="utf-8")
    (sortie / "resultat.json").write_text(json.dumps({
        "id": us["id"], "titre": us["titre"], "succes": succes, "fichiers": modifies,
        "plan": plan.get("plan", []), "resume": resume, "verifications": resultats,
    }, ensure_ascii=False, indent=2), encoding="utf-8")
    sortie_github("succes", "true" if succes else "false")
    print(f"Terminé : {len(modifies)} fichier(s), vérifications {'OK' if succes else 'en échec'}.")
    return 0


def terminer(args):
    resultat = json.loads((Path(args.sortie) / "resultat.json").read_text(encoding="utf-8"))
    etat = "✅ vérifications réussies" if resultat["succes"] else "⚠️ vérifications en échec (pull request en brouillon)"
    etapes = "".join(f"<li>{e}</li>" for e in resultat["plan"])
    AzureBoards().commenter(args.id, f"""🤖 <b>Agent SmartRecruit</b> : développement terminé, {etat}.<br>
<b>Plan suivi :</b><ol>{etapes}</ol>
<b>Pull request :</b> <a href="{args.pr}">{args.pr}</a><br>
Prochaine étape : relecture par l'équipe, fusion dans develop puis main → déploiement automatique sur Azure.""")
    return 0


def echec(args):
    lien = lien_du_run()
    try:
        AzureBoards().commenter(args.id, "🤖 <b>Agent SmartRecruit</b> : le développement automatique a échoué."
                                + (f' <a href="{lien}">Voir le journal</a>' if lien else ""))
    except ErreurBoards as err:
        print(f"::warning::{err}")
    return 0


class ErreurAgent(Exception):
    pass


def main(argv=None):
    parser = argparse.ArgumentParser(description="Agent SmartRecruit")
    sous = parser.add_subparsers(dest="commande", required=True)
    p = sous.add_parser("selection")
    p.add_argument("--id", default="")
    p.add_argument("--tag", default="agent")
    p = sous.add_parser("developper")
    p.add_argument("--id", type=int, required=True)
    p.add_argument("--sortie", required=True)
    p.add_argument("--modele", default=None)
    p.add_argument("--hors-ligne", action="store_true", help="tests : user story lue dans un fichier")
    p.add_argument("--user-story", default="")
    p = sous.add_parser("terminer")
    p.add_argument("--id", type=int, required=True)
    p.add_argument("--pr", required=True)
    p.add_argument("--sortie", required=True)
    p = sous.add_parser("echec")
    p.add_argument("--id", type=int, required=True)
    args = parser.parse_args(argv)
    commandes = {"selection": selection, "developper": developper, "terminer": terminer, "echec": echec}
    try:
        return commandes[args.commande](args)
    except (ErreurBoards, ErreurModele, ErreurAgent) as err:
        print(f"::error::{err}")
        return 1
    except Exception as err:  # erreur imprévue : message lisible dans GitHub, puis détail technique
        import traceback
        traceback.print_exc()
        print(f"::error::Erreur imprévue de l'agent : {type(err).__name__} : {err}")
        return 1


if __name__ == "__main__":
    sys.exit(main())
