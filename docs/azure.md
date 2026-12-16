# SmartRecruit sur Azure

Ce guide décrit les trois parties Azure du projet :

1. **Azure Boards** : gestion des sprints et du backlog.
2. **Azure Pipelines** : intégration et déploiement continus (fichier `azure-pipelines.yml`).
3. **Mise en ligne** : base PostgreSQL, backend sur App Service, frontend sur Static Web Apps.

Abonnement utilisé : **Azure for Students** (compte EMSI de Salma Souit). Région : **Spain Central**.

## Architecture cible

| Partie | Service Azure | Offre |
|---|---|---|
| Base de données | Azure Database for PostgreSQL – Flexible Server | Burstable B1MS (gratuit 12 mois, dans la limite de 750 h/mois) |
| Backend Spring Boot | Azure App Service (Linux, Java 17) | Plan F1 (gratuit) |
| Frontend React | Azure Static Web Apps | Free |
| CI/CD | Azure Pipelines | 1 job parallèle gratuit (attribué automatiquement) |
| Suivi du projet | Azure Boards | Gratuit |

---

## Partie 1 – Azure DevOps et Azure Boards

### 1.1 Créer l'organisation et le projet

1. Aller sur https://dev.azure.com et se connecter avec le compte Azure for Students.
2. Organisation créée : `codevision-smartrecruit` (facturation liée à l'abonnement Azure for Students de Salma Souit).
3. **New project** : nom `SmartRecruit`, visibilité **Private**.
4. **Advanced** → *Version control* : Git, *Work item process* : **Basic** → **Create**.
5. Inviter Salma Farrouj : **Organization settings** → **Users** → **Add users** → `selmalhdr@gmail.com`, accès **Basic**, projet **SmartRecruit**.

### 1.2 Accès gratuit aux Pipelines

Le formulaire de demande de parallélisme n'est plus nécessaire : l'organisation étant liée à un abonnement Azure, le job parallèle gratuit est attribué automatiquement. Vérification : **Organization settings** → **Pipelines** → **Parallel jobs**.

### 1.3 Créer les 8 sprints

**Project settings** → **Boards** → **Project configuration** → **Iterations** : créer `Sprint 1` à `Sprint 8` (2 semaines chacun), puis les cocher dans **Team configuration** → **Iterations**.

### 1.4 Importer le backlog

1. **Boards** → **Work items** → **Import Work Items** (menu `…`).
2. Choisir `docs/azure-boards-backlog-basic.csv` (processus Basic : type *Issue*) → **Upload** → **Save items**.
   Le fichier `docs/azure-boards-backlog.csv` est la variante pour un projet en processus Agile (type *User Story*).
3. Résultat : 7 epics et 30 issues, avec un tag par sprint.
4. Dans **Boards** → **Backlogs**, glisser chaque issue vers son sprint (colonne *Planning* à droite), en suivant son tag.
5. Passer les issues déjà réalisées (sprints 1 et 2) à l'état **Done** (sélection multiple → clic droit → **Edit** → State = Done).

État actuel : fait (sprints 1 à 8 planifiés, sprints 1 et 2 à l'état Done).

---

## Partie 2 – Base de données PostgreSQL

1. Portail Azure → **Azure Database for PostgreSQL flexible servers** → **Create**.
2. Groupe de ressources : `rg-smartrecruit` (nouveau).
3. Nom du serveur : `smartrecruit-db-souit` ; région **Spain Central**.
   L'abonnement Azure for Students n'autorise que certaines régions (règle *Allowed resource deployment regions*, visible dans **Policy** → **Assignments**) : Canada Central est refusée, Spain Central et Switzerland North sont autorisées. Toutes les ressources du projet sont créées en Spain Central.
4. **PostgreSQL version** : 16 ; **Workload type** : *Dev/Test* ; **Compute + storage** : *Burstable, B1ms*, 32 Go (vérifier après chaque changement de région : le portail remet B2s, qui est payant).
5. Authentification : *PostgreSQL authentication only* ; utilisateur `smartadmin` + mot de passe (le noter en lieu sûr).
6. **Networking** : *Public access* ; cocher **Allow public access from any Azure service** ; ajouter son adresse IP.
7. **Review + create** → **Create**.
8. Une fois créé : **Databases** → **Add** → `smartrecruit`.

État actuel : fait (serveur `smartrecruit-db-souit`, base `smartrecruit`).

URL JDBC :
```
jdbc:postgresql://smartrecruit-db-souit.postgres.database.azure.com:5432/smartrecruit?sslmode=require
```

---

## Partie 3 – Backend sur App Service

1. Portail → **App Services** → **Create** → **Web App**.
2. Groupe `rg-smartrecruit` ; nom `smartrecruit-api-souit` ; région **Spain Central** ; **Publish** : *Code* ; **Runtime stack** : *Java 17* ; **Java web server stack** : *Java SE (Embedded Web Server)* ; **OS** : *Linux*.
3. **Pricing plan** : **Free F1**. (Un abonnement étudiant ne permet qu'un seul plan Linux gratuit.)
4. Une fois créée : **Settings** → **Environment variables** → ajouter :

| Nom | Valeur |
|---|---|
| `SPRING_DATASOURCE_URL` | l'URL JDBC ci-dessus |
| `DB_USERNAME` | `smartadmin` |
| `DB_PASSWORD` | le mot de passe de la base |
| `APP_CORS_ALLOWEDORIGIN` | l'adresse du frontend (partie 4) |
| `SERVER_PORT` | `80` |

5. Test après déploiement : `https://<nom-app>.azurewebsites.net/api/health`.

Le plan F1 est limité (temps CPU par jour, mise en veille) : suffisant pour une démonstration.

---

## Partie 4 – Frontend sur Static Web Apps

1. Portail → **Static Web Apps** → **Create**.
2. Groupe `rg-smartrecruit` ; nom `smartrecruit-web` ; **Plan** : *Free* ; **Source** : *Other* (le déploiement se fait par Azure Pipelines).
   La liste des régions proposées pour Static Web Apps est courte : en choisir une qui fait partie des régions autorisées par l'abonnement (voir partie 2). Si aucune ne l'est, la création est refusée par la règle de régions.
3. Une fois créée : **Manage deployment token** → copier le jeton.
4. L'adresse du site s'affiche dans **Overview** (`https://….azurestaticapps.net`).

Le fichier `frontend/public/staticwebapp.config.json` redirige toutes les routes vers `index.html`, pour que React Router fonctionne (`/offres`, `/candidat`…).

---

## Partie 5 – Azure Pipelines

### 5.1 Connexion à Azure

Azure DevOps → **Project settings** → **Service connections** → **New** → *Azure Resource Manager* → *Workload identity federation (automatic)* → abonnement *Azure for Students*, groupe `rg-smartrecruit` → nom `azure-smartrecruit`.

### 5.2 Variables

**Pipelines** → **Library** → **+ Variable group** → nom `smartrecruit-azure` :

| Variable | Valeur | Secret |
|---|---|---|
| `AZURE_SERVICE_CONNECTION` | `azure-smartrecruit` | non |
| `BACKEND_APP_NAME` | nom de l'App Service | non |
| `VITE_API_URL` | `https://<nom-app>.azurewebsites.net/api` | non |
| `SWA_DEPLOYMENT_TOKEN` | jeton de la Static Web App | **oui** (cadenas) |

### 5.3 Créer le pipeline

1. **Pipelines** → **New pipeline** → **GitHub** → autoriser l'accès → dépôt `salmafarrouj/smartrecruit`.
2. **Existing Azure Pipelines YAML file** → branche `main` → `/azure-pipelines.yml` → **Run**.
3. À la première exécution, autoriser l'accès au groupe de variables et à la connexion de service (**Permit**).

Fonctionnement :
- **Stage CI** (toutes les branches) : tests backend, lint et build frontend, tests du module IA.
- **Stage Déploiement** (branche `main` uniquement) : déploiement du JAR sur App Service et du site sur Static Web Apps.

---

## Maîtriser les coûts

- Surveiller le crédit restant : https://www.microsoftazuresponsorships.com
- Rester sur les offres gratuites indiquées (B1ms, F1, Free).
- Après la soutenance, supprimer le groupe `rg-smartrecruit` pour tout arrêter d'un coup.
