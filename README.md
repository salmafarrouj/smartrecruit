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

- **Azure Boards** : backlog de 7 epics et 30 user stories répartis en 8 sprints. Le dépôt GitHub est connecté : un commit ou une pull request contenant
