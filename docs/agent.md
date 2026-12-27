# Agent SmartRecruit : de la user story au déploiement

L'agent transforme une user story d'**Azure Boards** en **pull request** prête à relire. Après la fusion, **Azure Pipelines** déploie sur Azure comme pour le reste du projet.

```
Azure Boards                 GitHub Actions (agent.yml)                       GitHub / Azure
────────────                 ──────────────────────────                       ──────────────
User story + tag « agent »  →  1. lit la user story, la passe à « Doing »
                               2. plan + choix des fichiers   (modèle d'IA)
                               3. écrit le code              (modèle d'IA)
                               4. tests / lint / build ──échec──► correction (2 fois au plus)
                               5. branche agent/AB<id> + commit « AB#<id> »  →  Pull request vers develop
Commentaire « PR ouverte »  ←  6. commente la user story                         CI GitHub + Azure Pipelines
                                                                                 Relecture humaine, fusion
                                                                                 develop → main
User story liée au déploiement  ◄──────────────────────────────────────────────  Déploiement Azure App Service
```

## Composants

| Fichier | Rôle |
|---|---|
| `.github/workflows/agent.yml` | Lance l'agent (à la main ou toutes les 30 minutes), crée la branche et la pull request |
| `agent/agent.py` | Logique de l'agent : plan, code, vérifications, corrections, description de la PR |
| `agent/azure_boards.py` | Lecture et commentaires des user stories (API REST Azure DevOps) |
| `agent/modele_ia.py` | Appel du modèle d'IA : **API Gemini** de Google (offre gratuite), au format compatible OpenAI |
| `agent/contexte.md` | Carte du projet donnée au modèle : architecture, conventions, règles |
| `agent/test_agent.py` | Tests de l'agent (`python -m pytest agent`) |

Aucune dépendance à installer : l'agent n'utilise que la bibliothèque standard de Python.

## Sécurité

- **Relecture humaine obligatoire** : l'agent ouvre une pull request, il ne fusionne jamais. Si ses vérifications échouent, la PR est ouverte en brouillon.
- **Fichiers autorisés** : seulement `backend/src`, `frontend/src`, `ia-module` et `docs`. L'agent ne peut modifier ni les workflows, ni `azure-pipelines.yml`, ni `pom.xml` / `package.json` (pas de nouvelle dépendance), ni `application.properties`.
- **Secrets** : le jeton Azure DevOps (`AZURE_DEVOPS_PAT`) et la clé de l'API Gemini (`GEMINI_API_KEY`) sont des secrets GitHub, jamais écrits dans le code ; la pull request est ouverte avec le jeton temporaire du workflow.
- **Traçabilité** : branche `agent/AB<id>`, commit et PR contenant `AB#<id>`, commentaires dans la user story.

## Mise en place (une seule fois)

### 1. Jeton Azure DevOps (Salma Farrouj ou Salma Souit)
1. Azure DevOps → icône **User settings** (en haut à droite) → **Personal access tokens** → **+ New Token**.
2. Nom : `agent-smartrecruit` ; organisation : `codevision-smartrecruit` ; expiration : 30 jours.
3. **Scopes** : *Custom defined* → **Work Items : Read & write** (rien d'autre).
4. **Create**, puis copier le jeton (il n'est affiché qu'une fois).

### 2. Secret GitHub (propriétaire du dépôt : Salma Farrouj)
GitHub → dépôt `smartrecruit` → **Settings** → **Secrets and variables** → **Actions** → **New repository secret** :
nom `AZURE_DEVOPS_PAT`, valeur = le jeton copié.

### 3. Clé de l'API Gemini
1. Aller sur https://aistudio.google.com (compte Google) → **Get API key** → **Create API key**.
2. GitHub → **Settings** → **Secrets and variables** → **Actions** → **New repository secret** :
   nom `GEMINI_API_KEY`, valeur = la clé.

### 4. Autoriser le workflow à ouvrir des pull requests
GitHub → **Settings** → **Actions** → **General** → *Workflow permissions* :
cocher **Read and write permissions** et **Allow GitHub Actions to create and approve pull requests** → **Save**.

## Utilisation

**Automatique** : dans Azure Boards, créer une user story à l'état *To Do* avec le tag **`agent`**. Dans les 30 minutes (jours ouvrés, 7 h – 19 h UTC), l'agent la prend en charge.

**À la main** (pour une démonstration) : GitHub → **Actions** → **Agent SmartRecruit** → **Run workflow** → saisir le numéro de la user story → **Run workflow**.

Ensuite :
1. suivre le run dans l'onglet **Actions** (résumé du plan et lien de la PR) ;
2. dans Azure Boards, la user story passe à *Doing* et reçoit les commentaires de l'agent ;
3. relire la pull request `🤖 AB#<id> : …`, vérifier la CI, puis **Merge** ;
4. ouvrir la PR `develop` → `main` et fusionner : Azure Pipelines déploie ;
5. mettre la user story à *Done*.

## Bien écrire une user story pour l'agent

L'agent fonctionne mieux sur une user story **petite et précise** :
- un titre clair ;
- la description « En tant que …, je veux …, afin de … » ;
- des critères d'acceptation vérifiables (ce qui doit s'afficher, où, dans quel cas). Le processus *Basic* n'a pas de champ « Acceptance Criteria » : les écrire à la fin de la description.

Exemple de démonstration :

> **Titre** : Afficher le nombre de jours restants avant la date limite d'une offre
> **Description** : En tant que candidat, je veux voir combien de jours il reste avant la date limite d'une offre, afin de postuler à temps.
> **Description (suite) – Critères d'acceptation** : la carte d'une offre affiche « Expire dans N jours » ; « Expire aujourd'hui » le dernier jour ; « Offre expirée » après la date limite.

## Limites

- Offre gratuite de l'API Gemini : nombre de requêtes limité par minute et par jour. L'agent attend et réessaie automatiquement en cas de limite par minute ; si le quota du jour est atteint, relancer plus tard. Avec l'offre gratuite, Google peut utiliser les échanges pour améliorer ses services : ne jamais mettre de données personnelles ni de secrets dans une user story.
- Si le modèle est surchargé (erreur 503) ou ne répond pas dans les 3 minutes, l'agent réessaie 3 fois, puis passe au modèle de secours `gemini-flash-lite-latest` (variable `AGENT_MODELES_SECOURS`). Il demande au modèle une réflexion courte (`reasoning_effort: low`) pour répondre plus vite.
- L'agent montre au modèle 8 fichiers au plus (40 000 caractères).
- GitHub Models, prévu au départ, a été arrêté par GitHub le 30 juillet 2026 ; le client est compatible OpenAI, donc un autre fournisseur peut remplacer Gemini en changeant `AGENT_API_URL` et le modèle.
- Il convient aux évolutions ciblées (un affichage, un filtre, un champ, une règle de validation), pas à un sprint entier.
- Le code proposé peut être imparfait : c'est pour cela que la relecture et la CI restent obligatoires.
