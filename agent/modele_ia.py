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
import socket
import time
import urllib.error
import urllib.request

URL_PAR_DEFAUT = "https://generativelanguage.googleapis.com/v1beta/openai/chat/completions"
MODELE_PAR_DEFAUT = "gemini-flash-latest"
# Modèles de secours, essayés dans l'ordre si le modèle choisi est surchargé ou ne répond pas
SECOURS_PAR_DEFAUT = "gemini-flash-lite-latest"
DELAI_REPONSE = 180          # secondes d'attente maximum pour une réponse
ESSAIS_PAR_MODELE = 3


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
        secours = os.environ.get("AGENT_MODELES_SECOURS", SECOURS_PAR_DEFAUT)
        self.modeles = list(dict.fromkeys([self.modele] + [m.strip() for m in secours.split(",") if m.strip()]))
        self.format_json = True   # désactivé si le fournisseur refuse response_format
        self.reflexion = True     # « reasoning_effort: low » : réponses plus rapides ; désactivé si refusé
        self.appels = 0
        fichier = os.environ.get("AGENT_REPONSES_SIMULEES")
        self._simulees = json.load(open(fichier, encoding="utf-8")) if fichier else None

    def _corps(self, modele, systeme, utilisateur):
        corps = {
            "model": modele,
            "temperature": 0.1,
            "messages": [
                {"role": "system", "content": systeme},
                {"role": "user", "content": utilisateur},
            ],
        }
        if self.format_json:
            corps["response_format"] = {"type": "json_object"}
        if self.reflexion:
            corps["reasoning_effort"] = "low"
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
        derniere_erreur = ""
        for modele in self.modeles:
            for tentative in range(1, ESSAIS_PAR_MODELE + 1):
                try:
                    resultat = self._appeler(modele, systeme, utilisateur)
                except _ModeleSuivant as err:
                    derniere_erreur = str(err)
                    print(f"  {modele} : {err}", flush=True)
                    break
                except _Reessayer as err:
                    derniere_erreur = str(err)
                    print(f"  {modele} : {err} (essai {tentative}/{ESSAIS_PAR_MODELE})", flush=True)
                    if tentative < ESSAIS_PAR_MODELE:
                        time.sleep(20 * tentative)
                    continue
                if modele != self.modele:
                    print(f"  Réponse obtenue avec le modèle de secours {modele}.", flush=True)
                    self.modele = modele
                    self.modeles = [modele]
                return resultat
            print(f"  {modele} indisponible, passage au modèle suivant.", flush=True)
        raise ErreurModele(f"Aucun modèle n'a répondu ({', '.join(self.modeles)}). Dernière erreur : {derniere_erreur}. "
                           "Le service est sans doute surchargé : relancez un peu plus tard.")

    def _appeler(self, modele, systeme, utilisateur):
        """Un appel HTTP. Lève _Reessayer pour les erreurs passagères (surcharge, délai dépassé)."""
        while True:
            req = urllib.request.Request(self.url, data=self._corps(modele, systeme, utilisateur), method="POST", headers={
                "Authorization": f"Bearer {self.cle}",
                "Content-Type": "application/json",
                "Accept": "application/json",
            })
            try:
                with urllib.request.urlopen(req, timeout=DELAI_REPONSE) as rep:
                    statut, brut = rep.status, rep.read().decode(errors="replace")
            except urllib.error.HTTPError as err:
                detail = _message_erreur(err.read().decode(errors="replace"))
                if err.code == 400 and self.format_json and "response_format" in detail:
                    self.format_json = False          # fournisseur sans mode JSON : on réessaie sans
                    continue
                if err.code == 400 and self.reflexion and "reasoning" in detail.lower():
                    self.reflexion = False            # modèle sans réglage de réflexion : on réessaie sans
                    continue
                if err.code == 413 or "too large" in detail.lower() or "context length" in detail.lower():
                    raise TropLong(detail) from err
                if err.code in (429, 500, 502, 503, 504):
                    raise _Reessayer(f"erreur {err.code} : {detail}") from err
                if err.code in (401, 403):
                    raise ErreurModele(f"Clé d'API refusée ({err.code}) : vérifiez le secret GEMINI_API_KEY. {detail}") from err
                if err.code == 404:
                    raise _ModeleSuivant(f"modèle introuvable : {detail}") from err
                raise ErreurModele(f"L'API d'IA a répondu {err.code} : {detail}") from err
            except (TimeoutError, socket.timeout) as err:
                raise _Reessayer(f"pas de réponse en {DELAI_REPONSE} s") from err
            except urllib.error.URLError as err:
                raise _Reessayer(f"API injoignable : {err.reason}") from err

            try:
                donnees = json.loads(brut)
                contenu = donnees["choices"][0]["message"]["content"] or ""
            except (json.JSONDecodeError, KeyError, IndexError, TypeError) as err:
                raise _Reessayer(f"réponse inattendue (statut {statut}) : {brut[:200] or '(vide)'}") from err
            try:
                return extraire_json(contenu)
            except json.JSONDecodeError as err:
                raise _Reessayer(f"réponse non JSON : {contenu[:200]}") from err


class _Reessayer(Exception):
    """Erreur passagère : on réessaie, puis on passe au modèle de secours."""


class _ModeleSuivant(Exception):
    """Modèle inutilisable : on passe directement au modèle de secours."""


def _message_erreur(texte):
    """Message lisible d'une erreur d'API (Gemini renvoie parfois une liste JSON)."""
    try:
        donnees = json.loads(texte)
        if isinstance(donnees, list) and donnees:
            donnees = donnees[0]
        erreur = donnees.get("error", donnees) if isinstance(donnees, dict) else donnees
        if isinstance(erreur, dict):
            return f"{erreur.get('status', '')} {erreur.get('message', '')}".strip()[:300]
    except (json.JSONDecodeError, AttributeError):
        pass
    return texte[:300]
