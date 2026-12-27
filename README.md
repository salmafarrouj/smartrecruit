# SmartRecruit – Plateforme intelligente de gestion du recrutement

[![CI](https://github.com/salmafarrouj/smartrecruit/actions/workflows/ci.yml/badge.svg)](https://github.com/salmafarrouj/smartrecruit/actions/workflows/ci.yml)

Projet de Fin d'Année (PFA) 2026–2027 – EMSI
**Équipe CodeVision** : Salma Souit · Salma Farrouj

> 🚀 **Application en ligne sur Azure** – sprints 1 à 8 développés : authentification, offres, CV, candidatures, matching IA, espace recruteur et administration.

## Application en ligne

- **Site** : https://smartrecruit-front-sf-dnc9gqcvaxargyf0.spaincentral-01.azurewebsites.net
- **API** : https://smartrecruit-api-sf-dddbagfyg7avcddm.spaincentral-01.azurewebsites.net/api/health
- **Comptes de démonstration** (mot de passe `demo`) : `candidat@demo.ma`, `recruteur@demo.ma`, `admin@demo.ma`

> Hébergement gratuit : au premier accès, l'application peut mettre environ 30 secondes à démarrer.

## Présentation

SmartRecruit centralise les offres d'emploi, les CV et les candidatures dans une application web :

- **Candidat** : créer son profil, importer son CV (PDF), rechercher des offres, postuler et suivre ses candidatures.
- **Recruteur** : publier et gérer ses offres, consulter les candidatures reçues, changer leur statut et voir un score de matching.
- **Administrateur** : gérer les comptes et consulter les statistiques.

Un module d'IA calcule un **score de correspondance** entre les compétences du candidat et celles de l'offre (par exemple, 3 compétences sur 4 donnent 75 %), avec la liste des compétences correspondantes et manquantes. Ce score est une aide à la décision, pas une décision automatique.

**Fonctionnement de l'IA.** Le texte du CV (PDF) est extrait, puis les compétences sont détectées grâce à un référentiel d'environ 70 compétences avec leurs synonymes (`js` → JavaScript, `k8s` → Kubernetes, `postgres` → PostgreSQL…). Le score compare les compétences du candidat (profil + CV) à celles de l'offre. Le back-end appelle le module Python (FastAPI) si la variable `IA_URL` est définie ; sinon, il utilise son analyse intégrée, qui applique le même référentiel.

## Technologies

| Partie | Technologie |
|---|---|
| Front-end | React.js (Vite) |
| Back-end / API | Java 17, Spring Boot, API REST |
| Sécurité | Spring Security (JWT prévu) |
| Base de données | PostgreSQL |
| Intelligence artificielle | Python, FastAPI |
| Conception / versionnement | UML (PlantUML), Git, GitHub |
| DevOps | Docker, Docker Compose, GitHub Actions, Azure DevOps (Boards et Pipelines) |
| Hébergement | Microsoft Azure (App Service, Azure Database for PostgreSQL) |

## Structure du dépôt

```
smartrecruit/
├── frontend/              # Application React.js
├── backend/               # API Spring Boot
├── ia-module/             # Module Python : analyse des CV et matching
├── .github/workflows/     # CI/CD GitHub Actions (ci.yml, cd.yml)
├── azure-pipelines.yml    # CI/CD Azure Pipelines (tests et déploiement sur Azure)
├── docker-compose.yml     # Lance toute l'application avec Docker
└── docs/
    ├── Cahier_des_charges_SmartRecruit.pdf
    ├── devops.md          # Processus DevOps (GitHub Actions, Docker)
    ├── azure.md           # Azure : Boards, Pipelines et mise en ligne
    ├── azure-boards-backlog-basic.csv   # Backlog importé dans Azure Boards
    └── uml/               # Diagrammes UML (PNG + code PlantUML)
```

## Conception UML

Les diagrammes se trouvent dans [`docs/uml`](docs/uml) :

- Diagramme de cas d'utilisation
- Diagramme de classes
- Diagrammes de séquence : connexion, publication d'une offre, candidature, matching

Le fichier `SmartRecruit_UML.puml` permet de régénérer les diagrammes avec PlantUML.

## Organisation Git

### Branches

| Branche | Rôle |
|---|---|
| `main` | Version stable, déployée automatiquement sur Azure |
| `develop` | Branche d'intégration du travail en cours |
| `feature/<nom>` | Une branche par fonctionnalité, créée depuis `develop` |

Exemples : `feature/interfaces`, `feature/devops`, `feature/azure`, `feature/publier-offre`.

### Règles

1. On ne travaille jamais directement sur `main`.
2. Chaque fonctionnalité est développée dans sa branche `feature/...`.
3. On fusionne dans `develop` par **pull request**, vérifiée par la CI et relue par l'autre membre.
4. Une fois validée, `develop` est fusionnée dans `main`, ce qui déclenche le déploiement.

### Messages de commit

Format : `type: description courte`, suivi de `AB#<id>` pour lier le commit à une user story d'Azure Boards.

- `feat:` nouvelle fonctionnalité, par exemple `feat: publier une offre AB#16`
- `fix:` correction de bug
- `docs:` documentation (README, UML)
- `ci:` pipelines CI/CD
- `refactor:` amélioration du code sans changement de comportement
- `test:` ajout ou modification de tests

## DevOps

### GitHub Actions

- **CI** : à chaque push ou pull request, le backend (tests JUnit), le frontend (lint et build) et le module IA (pytest) sont vérifiés, puis les images Docker sont construites.
- **CD** : à chaque fusion dans `main`, les images Docker sont publiées sur GitHub Container Registry.
- **Docker Compose** : toute l'application (PostgreSQL, API, front-end, module IA) se lance en une commande.

Détails : [docs/devops.md](docs/devops.md)

### Azure DevOps

- **Azure Boards** : backlog de 7 epics et 30 user stories répartis en 8 sprints. Le dépôt GitHub est connecté : un commit ou une pull request contenant `AB#<numéro>` est relié automatiquement à la user story.
- **Azure Pipelines** (`azure-pipelines.yml`) : à chaque pull request, la CI compile et teste le back-end, le front-end et le module IA. À chaque fusion dans `main`, le pipeline déploie sur Azure App Service (environnement `production`).
- **Hébergement Azure** : PostgreSQL Flexible Server, deux Web Apps (API et site) sur un plan App Service F1. Les secrets (mot de passe de la base, clé JWT) sont des variables d'environnement Azure, jamais dans le code.

Détails : [docs/azure.md](docs/azure.md)

### Agent IA : de la user story au déploiement

Un agent (`agent/`, workflow `.github/workflows/agent.yml`) transforme une user story d'Azure Boards en pull request :

1. on crée une user story avec le tag `agent` dans Azure Boards (ou on lance l'agent à la main avec son numéro) ;
2. l'agent la lit, la passe à l'état *Doing*, prépare un plan et écrit le code avec un modèle d'IA (GitHub Models) ;
3. il lance les vérifications (tests, lint, build) et corrige ses erreurs ;
4. il ouvre une pull request vers `develop` et commente la user story ;
5. l'équipe relit et fusionne : Azure Pipelines déploie automatiquement.

Détails : [docs/agent.md](docs/agent.md)

## Installation et lancement

### Avec Docker (le plus simple)

```bash
docker compose up --build
```

Front-end : http://localhost:5173 · API : http://localhost:8080/api/health · Module IA : http://localhost:8000/docs

### Sans Docker

Prérequis : Java 17, Maven, Node.js 22, PostgreSQL 16, Python 3.12.

```bash
# 1. Back-end (port 8080) – créer d'abord la base PostgreSQL "smartrecruit"
cd backend
mvn spring-boot:run

# 2. Front-end (port 5173)
cd frontend
npm install
npm run dev

# 3. Module IA (port 8000), facultatif : sans lui, le back-end analyse les CV lui-même
cd ia-module
pip install -r requirements.txt
uvicorn app:app --reload --port 8000
```

## Avancement

| Sprint | Contenu | État |
|---|---|---|
| 1 | Analyse des besoins et cahier des charges | ✅ Terminé |
| 2 | Conception UML, dépôt Git, DevOps, interfaces | ✅ Terminé |
| 3 | Authentification JWT et profils | ✅ Terminé |
| 4 | Gestion des offres d'emploi | ✅ Terminé |
| 5 | Import et analyse des CV | ✅ Terminé |
| 6 | Candidatures et suivi | ✅ Terminé |
| 7 | IA : score de matching, espace recruteur | ✅ Terminé |
| 8 | Administration, statistiques, agent IA, soutenance | 🔄 En cours (rapport et soutenance) |

## Documentation

- [Cahier des charges](docs/Cahier_des_charges_SmartRecruit.pdf)
- [Diagrammes UML](docs/uml)
- [DevOps (GitHub Actions, Docker)](docs/devops.md)
- [Azure (Boards, base, App Service, Pipelines)](docs/azure.md)
- [Agent IA](docs/agent.md)
