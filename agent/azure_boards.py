"""Accès à Azure Boards (API REST d'Azure DevOps).

Le jeton d'accès (PAT) est lu dans la variable d'environnement AZURE_DEVOPS_PAT :
il est stocké comme secret GitHub, jamais dans le code.
"""
import base64
import html
import json
import os
import re
import urllib.error
import urllib.parse
import urllib.request

API = "7.1"


class ErreurBoards(Exception):
    pass


def _texte(valeur_html):
    """Transforme le HTML d'un champ Azure Boards en texte simple."""
    if not valeur_html:
        return ""
    texte = re.sub(r"<\s*(br|/p|/div|/li|/h\d)\s*/?>", "\n", valeur_html, flags=re.I)
    texte = re.sub(r"<\s*li[^>]*>", "- ", texte, flags=re.I)
    texte = re.sub(r"<[^>]+>", "", texte)
    texte = html.unescape(texte)
    return re.sub(r"\n{3,}", "\n\n", texte).strip()


class AzureBoards:
    def __init__(self, organisation=None, projet=None, pat=None):
        self.organisation = organisation or os.environ.get("AZDO_ORG", "codevision-smartrecruit")
        self.projet = projet or os.environ.get("AZDO_PROJECT", "SmartRecruit")
        self.pat = pat if pat is not None else os.environ.get("AZURE_DEVOPS_PAT", "")
        if not self.pat:
            raise ErreurBoards("Le secret AZURE_DEVOPS_PAT est absent (GitHub > Settings > Secrets and variables > Actions).")
        projet_url = urllib.parse.quote(self.projet)
        self.base = f"https://dev.azure.com/{self.organisation}/{projet_url}/_apis/wit"

    # ------------------------------------------------------------------ HTTP
    def _requete(self, methode, url, corps=None, type_contenu="application/json"):
        jeton = base64.b64encode(f":{self.pat}".encode()).decode()
        donnees = json.dumps(corps).encode() if corps is not None else None
        req = urllib.request.Request(url, data=donnees, method=methode, headers={
            "Authorization": f"Basic {jeton}",
            "Content-Type": type_contenu,
            "Accept": "application/json",
        })
        try:
            with urllib.request.urlopen(req, timeout=30) as rep:
                contenu = rep.read().decode()
        except urllib.error.HTTPError as err:
            detail = err.read().decode(errors="replace")[:300]
            if err.code in (401, 203):
                raise ErreurBoards("Jeton Azure DevOps refusé : vérifiez le secret AZURE_DEVOPS_PAT (droit Work Items : Read & write, date d'expiration).") from err
            raise ErreurBoards(f"Azure Boards a répondu {err.code} : {detail}") from err
        if contenu.lstrip().startswith("<"):
            # Azure DevOps renvoie une page de connexion HTML quand le jeton est invalide
            raise ErreurBoards("Jeton Azure DevOps refusé : vérifiez le secret AZURE_DEVOPS_PAT.")
        return json.loads(contenu) if contenu else {}

    # --------------------------------------------------------------- lecture
    def lire(self, identifiant):
        brut = self._requete("GET", f"{self.base}/workitems/{int(identifiant)}?api-version={API}")
        champs = brut.get("fields", {})
        return {
            "id": brut.get("id", int(identifiant)),
            "type": champs.get("System.WorkItemType", ""),
            "etat": champs.get("System.State", ""),
            "titre": champs.get("System.Title", ""),
            "description": _texte(champs.get("System.Description")),
            "criteres": _texte(champs.get("Microsoft.VSTS.Common.AcceptanceCriteria")),
            "tags": champs.get("System.Tags", ""),
        }

    def prochaine_user_story(self, tag="agent", etat="To Do"):
        """Plus ancienne user story portant le tag donné et encore à faire (ou None)."""
        wiql = (
            "SELECT [System.Id] FROM WorkItems "
            "WHERE [System.TeamProject] = @project "
            f"AND [System.Tags] CONTAINS '{tag}' AND [System.State] = '{etat}' "
            "ORDER BY [System.CreatedDate] ASC"
        )
        brut = self._requete("POST", f"{self.base}/wiql?api-version={API}", {"query": wiql})
        elements = brut.get("workItems", [])
        return elements[0]["id"] if elements else None

    # ------------------------------------------------------------- écriture
    def commenter(self, identifiant, texte_html):
        self._requete("POST", f"{self.base}/workItems/{int(identifiant)}/comments?api-version={API}-preview.4",
                      {"text": texte_html})

    def changer_etat(self, identifiant, etat):
        self._requete("PATCH", f"{self.base}/workitems/{int(identifiant)}?api-version={API}",
                      [{"op": "add", "path": "/fields/System.State", "value": etat}],
                      type_contenu="application/json-patch+json")
