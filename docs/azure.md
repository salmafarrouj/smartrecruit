# SmartRecruit sur Azure

Ce guide décrit les trois parties Azure du projet :

1. **Azure Boards** : gestion des sprints et du backlog.
2. **Azure Pipelines** : intégration et déploiement continus (fichier `azure-pipelines.yml`).
3. **Mise en ligne** : base PostgreSQL, backend et frontend sur deux Web Apps App Service (plan F1 commun).

Abonnement utilisé : **Azure for Students** (compte EMSI de Salma Souit). Région : **Spain Central**.

## Architecture cible

| Partie | Service Azure | Offre |
|---|---|---|
| Base de données | Azure Database for PostgreSQL – Flexible Server | Burstable B1MS (gratuit 12 mois, dans la limite de 750 h/mois) |
| Backend Spring Boot | Azure App Service (Linux, Java 17) | Plan F1 (gratuit) |
| Frontend React | Azure App Service (Linux, Node 22) | Même plan F1 que le backend |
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
2. Groupe `rg-smartrecruit` ; nom `smartrecruit-api-sf` ; **Publish** : *Code* ; **Runtime stack** : *Java 17* ; **Java web server stack** : *Java SE (Embedded Web Server)* ; **OS** : *Linux* ; région **Spain Central**.
3. **Linux plan** : nouveau plan `plan-smartrecruit`, **Free F1**. Application Insights : non.
4. **Settings** → **Environment variables** → ajouter puis **Apply** → **Confirm** :

| Nom | Valeur |
|---|---|
| `SPRING_DATASOURCE_URL` | l'URL JDBC de la partie 2 |
| `DB_USERNAME` | `smartadmin` |
| `DB_PASSWORD` | le mot de passe de la base |
| `SERVER_PORT` | `80` |
| `APP_CORS_ALLOWEDORIGIN` | `https://smartrecruit-front-sf-dnc9gqcvaxargyf0.spaincentral-01.azurewebsites.net` |

5. Adresse : `https://smartrecruit-api-sf-dddbagfyg7avcddm.spaincentral-01.azurewebsites.net` — test : `/api/health`.

Le plan F1 est limité (60 min de CPU par jour, mise en veille sans *Always on*) : suffisant pour une démonstration.

---

## Partie 4 – Frontend sur App Service

Static Web Apps n'est disponible que dans 5 régions (West Europe, East US 2, Central US, West US 2, East Asia) ; West Europe a été refusée par la règle de régions de l'abonnement étudiant. Le frontend est donc hébergé dans une deuxième Web App, sur le même plan F1 (gratuit).

1. Portail → **App Services** → **Create** → **Web App**.
2. Groupe `rg-smartrecruit` ; nom `smartrecruit-front-sf` ; **Publish** : *Code* ; **Runtime stack** : *Node 22 LTS* ; **OS** : *Linux* ; région **Spain Central** ; plan existant `plan-smartrecruit`.
3. **Configuration** → **Stack settings** → **Startup command** : `pm2 serve /home/site/wwwroot --no-daemon --spa` (sert le build React et renvoie `index.html` pour `/candidat`, `/recruteur`…).
4. Adresse : `https://smartrecruit-front-sf-dnc9gqcvaxargyf0.spaincentral-01.azurewebsites.net`.

Le fichier `frontend/public/staticwebapp.config.json` n'est utile que pour Static Web Apps ; il est conservé si l'on change de région plus tard.

### Module IA (facultatif)

Sans module IA en ligne, le back-end analyse les CV lui-même (même référentiel de compétences). Pour déployer le module Python :

1. Portail → **App Services** → **Create** → **Web App** : groupe `rg-smartrecruit` ; nom `smartrecruit-ia-sf` ; *Code* ; **Runtime stack** *Python 3.12* ; *Linux* ; **Spain Central** ; plan existant `plan-smartrecruit`.
2. Dans le groupe de variables `smartrecruit-azure`, ajouter `IA_APP_NAME` = `smartrecruit-ia-sf` : le pipeline déploie alors le module à chaque fusion dans `main`.
3. Sur la Web App du back-end (`smartrecruit-api-sf`) → **Environment variables**, ajouter `IA_URL` = l'adresse https de `smartrecruit-ia-sf` (sans `/` final), puis **Apply**.

Vérification : `https://<adresse du module IA>/health` répond `{"status":"ok"}`. Dans l'espace candidat, la source affichée sous les compétences devient « Module IA (Python) ».

---

## Partie 5 – Azure Pipelines

### 5.1 Connexion à Azure

Azure DevOps → **Project settings** → **Service connections** → **New** → *Azure Resource Manager* → *App registration (automatic)*, *Workload identity federation* → abonnement *Azure for Students*, groupe `rg-smartrecruit` → nom `azure-smartrecruit` (ce nom est écrit dans `azure-pipelines.yml`) → cocher *Grant access permission to all pipelines*. À faire avec le compte propriétaire de l'abonnement (Salma Souit).

### 5.2 Variables

**Pipelines** → **Library** → **+ Variable group** → nom `smartrecruit-azure` :

| Variable | Valeur | Secret |
|---|---|---|
| `BACKEND_APP_NAME` | `smartrecruit-api-sf` | non |
| `FRONTEND_APP_NAME` | `smartrecruit-front-sf` | non |
| `VITE_API_URL` | `https://smartrecruit-api-sf-dddbagfyg7avcddm.spaincentral-01.azurewebsites.net/api` | non |
| `IA_APP_NAME` | `smartrecruit-ia-sf` (facultatif : sans elle, le module IA n'est pas déployé) | non |

### 5.3 Créer le pipeline

1. **Pipelines** → **New pipeline** → **GitHub** → autoriser l'accès → dépôt `salmafarrouj/smartrecruit`.
2. **Existing Azure Pipelines YAML file** → branche `main` → `/azure-pipelines.yml` → **Run**.
3. À la première exécution, autoriser l'accès au groupe de variables et à la connexion de service (**Permit**).

Fonctionnement :
- **Stage CI** (toutes les branches) : tests backend, lint et build frontend, tests du module IA.
- **Stage Déploiement** (branche `main` uniquement) : déploiement du JAR et du site React sur les deux Web Apps.

### 5.4 Environnement « production »

Les jobs de déploiement utilisent l'environnement `production` (créé automatiquement au premier déploiement). **Pipelines** → **Environments** → **production** affiche l'historique des mises en production, avec les commits et les user stories liés. Option : **Approvals and checks** → **Approvals** pour exiger une validation avant chaque déploiement.

### 5.5 Lier le code aux user stories

Écrire `AB#<id>` dans le message de commit ou la description de la pull request (ex. : `feat: publier une offre AB#16`). Grâce à la connexion GitHub (Project settings → Boards → GitHub connections), le commit, la pull request et le build apparaissent dans la section **Development** de la user story.

---

## Maîtriser les coûts

- Surveiller le crédit restant : https://www.microsoftazuresponsorships.com
- Rester sur les offres gratuites indiquées (B1ms, F1).
- Après la soutenance, supprimer le groupe `rg-smartrecruit` pour tout arrêter d'un coup.
