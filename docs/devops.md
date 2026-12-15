# Processus DevOps – SmartRecruit

Ce document décrit comment le code de SmartRecruit passe du poste d'un développeur à une application testée et prête à être déployée.

## Vue d'ensemble

```mermaid
flowchart LR
    A[Développeuse<br/>branche feature/...] -->|git push| B[GitHub]
    B -->|Pull request<br/>vers develop| C[CI<br/>GitHub Actions]
    C -->|Build + tests OK| D[Relecture<br/>par le binôme]
    D -->|Merge| E[develop]
    E -->|Pull request<br/>fin de sprint| F[main]
    F -->|CD<br/>GitHub Actions| G[Images Docker<br/>ghcr.io]
    G -->|docker compose up| H[Application<br/>déployée]
```

## 1. Planification (Plan)

- Le travail est découpé en **8 sprints** de 2 semaines (voir le cahier des charges).
- Les tâches et les bugs sont suivis dans **GitHub Issues** et un tableau **GitHub Projects** (À faire / En cours / Terminé).

## 2. Développement et gestion du code (Code)

| Branche | Rôle |
|---|---|
| `main` | Version stable, livrée en fin de sprint |
| `develop` | Intégration du travail en cours |
| `feature/<nom>` | Une branche par fonctionnalité |

Règles :
1. Chaque fonctionnalité est développée dans une branche `feature/...` créée depuis `develop`.
2. Les commits suivent le format `type: description` (`feat`, `fix`, `docs`, `test`, `refactor`).
3. La fusion se fait uniquement par **pull request**, après la CI verte et la relecture de l'autre membre.

## 3. Intégration continue – CI (Build & Test)

Fichier : [`.github/workflows/ci.yml`](../.github/workflows/ci.yml)

Déclenchée à **chaque push et pull request** sur `main` et `develop`.

| Job | Ce qu'il vérifie |
|---|---|
| Backend (Spring Boot) | Compilation Maven + tests JUnit (`mvn verify`) |
| Frontend (React) | Installation, qualité du code (`oxlint`), build Vite |
| Module IA (Python) | Tests du calcul de matching (`pytest`) |
| Images Docker | Construction des 3 images avec `docker compose build` |

Si un job échoue, la pull request affiche une croix rouge ❌ et ne doit pas être fusionnée.

## 4. Conteneurisation (Package)

Chaque partie a son **Dockerfile** :

| Service | Image de base | Port |
|---|---|---|
| `backend` | Maven (build) → Eclipse Temurin 17 JRE | 8080 |
| `frontend` | Node 22 (build) → Nginx | 80 (exposé en 5173) |
| `ia-module` | Python 3.12 slim | 8000 |
| `db` | PostgreSQL 16 | 5432 |

Les Dockerfiles du backend et du frontend utilisent un **build multi-étapes** : les outils de compilation ne sont pas dans l'image finale, qui reste légère.

## 5. Déploiement continu – CD (Release & Deploy)

Fichier : [`.github/workflows/cd.yml`](../.github/workflows/cd.yml)

Déclenché à **chaque fusion dans `main`** :
1. Construction des images Docker des 3 services.
2. Publication sur **GitHub Container Registry** :
   - `ghcr.io/salmafarrouj/smartrecruit-backend`
   - `ghcr.io/salmafarrouj/smartrecruit-frontend`
   - `ghcr.io/salmafarrouj/smartrecruit-ia-module`
3. Chaque image porte deux tags : `latest` et l'identifiant du commit (pour revenir à une version précise).

## 6. Exécution (Operate)

Toute l'application se lance avec une seule commande, depuis la racine du dépôt :

```bash
docker compose up --build
```

| Adresse | Service |
|---|---|
| http://localhost:5173 | Front-end React |
| http://localhost:8080/api/health | API Spring Boot |
| http://localhost:8000/docs | Module IA (FastAPI) |

Arrêter : `docker compose down` (ajouter `-v` pour effacer aussi la base de données).

## 7. Suivi (Monitor)

- Endpoint de santé de l'API : `GET /api/health`
- Endpoint de santé du module IA : `GET /health`
- Historique des exécutions CI/CD : onglet **Actions** du dépôt GitHub.

## Sécurité

- Aucun mot de passe dans le code : ils passent par des **variables d'environnement** (`DB_PASSWORD`) ou les **secrets GitHub**.
- Les fichiers `.env` et les CV importés (`uploads/`) sont exclus de Git (`.gitignore`).
