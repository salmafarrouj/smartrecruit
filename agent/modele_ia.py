"""Appel du modèle d'IA via GitHub Models (API compatible OpenAI, gratuite).

Dans GitHub Actions, le jeton intégré GITHUB_TOKEN suffit si le workflow a la
permission « models: read ». Aucun secret supplémentaire n'est nécessaire.

Pour les tests, AGENT_REPONSES_SIMULEES peut pointer vers un fichier JSON
contenant la liste des réponses à renvoyer, dans l'ordre.
"""
import json
import os
import re
import time
import urllib.error
import urllib.request

URL = "https://models.github.ai/inference/chat/completions"


class ErreurModele(Exception):
    pass


class TropLong(ErreurModele):
    """La demande dépasse la taille acceptée par le modèle."""


def extraire_json(texte):
    """Récupère l'objet JSON d'une réponse, même entourée de ```json ... ```."""
    texte = texte.strip()
    texte = re.sub(r"^```(?:json)?\s*|\s*```$", "", texte)
    try:
        return json.loads(texte)
    except json.JSONDecodeError:
        debut, fin = texte.find("{"), texte.rfind("}")
        if debut != -1 and fin > debut:
            return json.loads(texte[debut:fin + 1])
        raise


class ModeleIA:
    def __init__(self, modele=None, jeton=None):
        self.modele = modele or os.environ.get("AGENT_MODELE") or "openai/gpt-4.1"
        self.jeton = jeton if jeton is not None else os.environ.get("GITHUB_TOKEN", "")
        self.appels = 0
        fichier = os.environ.get("AGENT_REPONSES_SIMULEES")
        self._simulees = json.load(open(fichier, encoding="utf-8")) if fichier else None

    def demander_json(self, systeme, utilisateur):
        """Envoie la conversation et renvoie la réponse sous forme de dictionnaire."""
        self.appels += 1
        if self._simulees is not None:
            if not self._simulees:
                raise ErreurModele("Plus de réponse simulée disponible.")
            reponse = self._simulees.pop(0)
            return reponse if isinstance(reponse, dict) else extraire_json(reponse)

        if not self.jeton:
            raise ErreurModele("GITHUB_TOKEN absent : le workflow doit avoir la permission « models: read ».")
        corps = json.dumps({
            "model": self.modele,
            "temperature": 0.1,
            "response_format": {"type": "json_object"},
            "messages": [
                {"role": "system", "content": systeme},
                {"role": "user", "content": utilisateur},
            ],
        }).encode()
        for tentative in range(3):
            req = urllib.request.Request(URL, data=corps, method="POST", headers={
                "Authorization": f"Bearer {self.jeton}",
                "Content-Type": "application/json",
                "Accept": "application/json",
            })
            try:
                with urllib.request.urlopen(req, timeout=180) as rep:
                    donnees = json.loads(rep.read().decode())
                contenu = donnees["choices"][0]["message"]["content"]
                try:
                    return extraire_json(contenu)
                except json.JSONDecodeError as err:
                    raise ErreurModele(f"Réponse du modèle illisible : {contenu[:300]}") from err
            except urllib.error.HTTPError as err:
                detail = err.read().decode(errors="replace")[:400]
                if err.code == 413 or "tokens_limit_reached" in detail or "too large" in detail.lower():
                    raise TropLong(detail) from err
                if err.code == 429:
                    raise ErreurModele("Quota gratuit de GitHub Models atteint pour aujourd'hui : réessayez plus tard "
                                       "ou choisissez un modèle plus léger (ex. openai/gpt-4.1-mini).") from err
                if err.code in (401, 403):
                    raise ErreurModele(f"Accès à GitHub Models refusé ({err.code}) : vérifiez la permission "
                                       f"« models: read » du workflow. {detail}") from err
                if err.code >= 500 and tentative < 2:
                    time.sleep(10 * (tentative + 1))
                    continue
                raise ErreurModele(f"GitHub Models a répondu {err.code} : {detail}") from err
            except urllib.error.URLError as err:
                if tentative < 2:
                    time.sleep(10)
                    continue
                raise ErreurModele(f"GitHub Models injoignable : {err}") from err
        raise ErreurModele("GitHub Models n'a pas répondu.")
