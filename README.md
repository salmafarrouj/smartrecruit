# SmartRecruit – Plateforme intelligente de gestion du recrutement

[![CI](https://github.com/salmafarrouj/smartrecruit/actions/workflows/ci.yml/badge.svg)](https://github.com/salmafarrouj/smartrecruit/actions/workflows/ci.yml)

Projet de Fin d'Année (PFA) 2026–2027 – EMSI
**Équipe CodeVision** : Salma Souit · Salma Farrouj

> 🚧 **Projet en cours de développement.**
> Étape actuelle : **Sprint 2 – Conception UML et préparation du projet.**
> Le code de l'application sera ajouté à partir du sprint 3.

## Présentation

SmartRecruit **permettra** de centraliser les offres d'emploi, les CV et les candidatures dans une application web :

- **Candidat** : créer son profil, importer son CV (PDF), rechercher des offres, postuler et suivre ses candidatures.
- **Recruteur** : publier et gérer ses offres, consulter les candidatures reçues, changer leur statut et voir un score de matching.
- **Administrateur** : gérer les comptes et consulter les statistiques.

Un module d'IA analysera les CV et calculera un **score de correspondance** entre les compétences du candidat et celles de l'offre (par exemple, 3 compétences sur 4 donnent 75 %). Ce score est une aide à la décision, pas une décision automatique.

## Technologies prévues

| Partie | Technologie |
|---|---|
| Front-end | React.js |
| Back-end / API | Java, Spring Boot, API REST |
| Sécurité | Spring Security, JWT |
| Base de données | PostgreSQL |
| Intelligence artificielle | Python |
| Conception / versionnement | UML (PlantUML), Git, GitHub |
| DevOps | Docker, Docker Compose, GitHub Actions (CI/CD) |

## Structure du dépôt

```
smartrecruit/
├── frontend/     # Application React.js
├── backend/      # API Spring Boot
├── ia-module/    # Module Python : analyse des CV et matching
├── .github/workflows/   # Pipelines CI/CD (GitHub Actions)
├── docker-compose.yml   # Lance toute l'application avec Docker
└── docs/
    ├── Cahier_des_charges_SmartRecruit.pdf
    ├── devops.md # Processus DevOps
    └── uml/      # Diagrammes UML (PNG + code PlantUML)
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
| `main` | Version stable, démontrable (livraison de fin de sprint) |
| `develop` | Branche d'intégration du travail en cours |
| `feature/<nom>` | Une branche par fonctionnalité, créée depuis `develop` |

Exemples : `feature/authentification`, `feature/offres`, `feature/candidatures`, `feature/tableaux-de-bord`, `feature/ia-matching`.

### Règles

1. On ne travaille jamais directement sur `main`.
2. Chaque fonctionnalité est développée dans sa branche `feature/...`.
3. On fusionne dans `develop` par **pull request**, relue par l'autre membre.
4. En fin de sprint, `develop` est fusionnée dans `main`.

### Messages de commit

Format : `type: description courte`

- `feat:` nouvelle fonctionnalité, par exemple `feat: ajout de la page de connexion`
- `fix:` correction de bug
- `docs:` documentation (README, UML)
- `refactor:` amélioration du code sans changement de comportement
- `test:` ajout ou modification de tests

## DevOps

- **CI** : à chaque push ou pull request, GitHub Actions compile et teste le backend, le frontend et le module IA.
- **CD** : à chaque fusion dans `main`, les images Docker sont publiées sur GitHub Container Registry.
- **Docker Compose** : toute l'application (PostgreSQL, API, front-end, module IA) se lance en une commande.

Détails : [docs/devops.md](docs/devops.md)

## Installation et lancement

### Avec Docker (le plus simple)

```bash
docker compose up --build
```

Front-end : http://localhost:5173 · API : http://localhost:8080/api/health · Module IA : http://localhost:8000/docs


> Cette section sera complétée au fur et à mesure du développement (sprints 3 à 8).

### Prérequis

- Java 17+ et Maven
- Node.js 18+ et npm
- PostgreSQL 15+
- Python 3.10+

### Sans Docker

```bash
# 1. Back-end (port 8080) – créer d'abord la base PostgreSQL "smartrecruit"
cd backend
mvn spring-boot:run

# 2. Front-end (port 5173)
cd frontend
npm install
npm run dev

# 3. Module IA (port 8000)
cd ia-module
pip install -r requirements.txt
uvicorn app:app --reload --port 8000
```

Le détail de chaque partie est dans son propre README (`backend/`, `frontend/`, `ia-module/`).

## Avancement

| Sprint | Contenu | État |
|---|---|---|
| 1 | Analyse des besoins et cahier des charges | ✅ Terminé |
| 2 | Conception UML, dépôt Git, structure du projet | 🔄 En cours |
| 3 | Authentification et gestion des utilisateurs | ⏳ À venir |
| 4 | Gestion des offres d'emploi | ⏳ À venir |
| 5 | Gestion des candidatures | ⏳ À venir |
| 6 | Tableaux de bord | ⏳ À venir |
| 7 | IA : analyse des CV et matching | ⏳ À venir |
| 8 | Tests, déploiement et soutenance | ⏳ À venir |

## Planning

8 sprints de 2 semaines. Voir le détail dans le [cahier des charges](docs/Cahier_des_charges_SmartRecruit.pdf).
