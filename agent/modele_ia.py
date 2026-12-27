"""Appel du modèle d'IA par une API compatible OpenAI (« chat completions »).

Par défaut : API Gemini de Google (offre gratuite, clé créée sur https://aistudio.google.com).
La clé est lue dans AGENT_API_KEY, alimentée par le secret GitHub GEMINI_API_KEY :
elle n'est jamais écrite dans le code. Un autre fournisseur compatible OpenAI peut être
utilisé en changeant AGENT_API_URL et AGENT_MODELE.

Pour les tests, AGENT_REPONSES_SIMULEES peut pointer vers un fichier JSON
contenant la liste des réponses à renvoyer, dans l'ordre.
"""
import json
import os
import re
import time
import urllib.error
import urllib.request

URL_PAR_DEFAUT = "https://generativelanguage.googleapis.com/v1beta/openai/chat/completions"
MODELE_PAR_DEFAUT = "gemini-flash-latest"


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
    def __init__(self, modele=None, cle=None, url=None):
        self.modele = modele or os.environ.get("AGENT_MODELE") or MODELE_PAR_DEFAUT
        self.cle = cle if cle is not None else os.environ.get("AGENT_API_KEY", "")
        self.url = url or os.environ.get("AGENT_API_URL") or URL_PAR_DEFAUT
        self.format_json = True   # désactivé si le fournisseur refuse response_format
        self.appels = 0
        fichier = os.environ.get("AGENT_REPONSES_SIMULEES")
        self._simulees = json.load(open(fichier, encoding="utf-8")) if fichier else None

    def _corps(self, systeme, utilisateur):
        corps = {
            "model": self.modele,
            "temperature": 0.1,
            "messages": [
                {"role": "system", "content": systeme},
                {"role": "user", "content": utilisateur},
            ],
        }
        if self.format_json:
            corps["response_format"] = {"type": "json_object"}
        return json.dumps(corps).encode()

    def demander_json(self, systeme, utilisateur):
        """Envoie la conversation et renvoie la réponse sous forme de dictionnaire."""
        self.appels += 1
        if self._simulees is not None:
            if not self._simulees:
                raise ErreurModele("Plus de réponse simulée disponible.")
            reponse = self._simulees.pop(0)
            return reponse if isinstance(reponse, dict) else extraire_json(reponse)

        if not self.cle:
            raise ErreurModele("Clé d'API absente : ajoutez le secret GitHub GEMINI_API_KEY "
                               "(Settings > Secrets and variables > Actions).")
        tentative = 0
        while True:
            tentative += 1
            req = urllib.request.Request(self.url, data=self._corps(systeme, utilisateur), method="POST", headers={
                "Authorization": f"Bearer {self.cle}",
                "Content-Type": "application/json",
                "Accept": "application/json",
            })
            try:
                with urllib.request.urlopen(req, timeout=300) as rep:
                    statut, brut = rep.status, rep.read().decode(errors="replace")
            except urllib.error.HTTPError as err:
                detail = err.read().decode(errors="replace")[:500]
                if err.code == 400 and self.format_json and "response_format" in detail:
                    self.format_json = False          # fournisseur sans mode JSON : on réessaie sans
                    continue
                if err.code == 413 or "too large" in detail.lower() or "context length" in detail.lower():
                    raise TropLong(detail) from err
                if err.code == 429:
                    if tentative < 3:
                        time.sleep(30 * tentative)    # limite par minute de l'offre gratuite
                        continue
                    raise ErreurModele("Quota de l'API d'IA atteint : réessayez plus tard. " + detail) from err
                if err.code in (401, 403):
                    raise ErreurModele(f"Clé d'API refusée ({err.code}) : vérifiez le secret GEMINI_API_KEY. {detail}") from err
                if err.code == 404:
                    raise ErreurModele(f"Modèle « {self.modele} » introuvable : choisissez un modèle disponible "
                                       f"dans Google AI Studio. {detail}") from err
                if err.code >= 500 and tentative < 3:
                    time.sleep(15 * tentative)
                    continue
                raise ErreurModele(f"L'API d'IA a répondu {err.code} : {detail}") from err
            except urllib.error.URLError as err:
                if tentative < 3:
                    time.sleep(10)
                    continue
                raise ErreurModele(f"API d'IA injoignable : {err}") from err

            try:
                donnees = json.loads(brut)
                contenu = donnees["choices"][0]["message"]["content"] or ""
            except (json.JSONDecodeError, KeyError, IndexError, TypeError) as err:
                raise ErreurModele(f"Réponse inattendue de l'API d'IA (statut {statut}) : {brut[:300] or '(vide)'}") from err
            try:
                return extraire_json(contenu)
            except json.JSONDecodeError as err:
                raise ErreurModele(f"Le modèle n'a pas répondu en JSON : {contenu[:300]}") from err
