# Back-end – Spring Boot

API REST de SmartRecruit (Java 17, Spring Boot 3, PostgreSQL).

## Structure

```
src/main/java/com/codevision/smartrecruit/
├── SmartRecruitApplication.java   # Point d'entrée
├── config/        # Sécurité (Spring Security, CORS, BCrypt)
├── controller/    # API REST (HealthController pour tester)
├── service/       # Logique métier (sprints 3 à 7)
├── repository/    # Accès aux données (Spring Data JPA)
├── entity/        # Entités JPA issues du diagramme de classes
├── dto/           # Objets échangés avec le front-end
└── security/      # JWT (sprint 3)
```

Entités : `Utilisateur` (abstraite) → `Candidat`, `Recruteur`, `Administrateur` ; `Entreprise`, `CV`, `Competence`, `Offre`, `Candidature`, `Matching` ; énumérations `Role`, `StatutCandidature`, `TypeContrat`.

## Lancer le projet

1. Créer la base PostgreSQL :
   ```sql
   CREATE DATABASE smartrecruit;
   ```
2. Vérifier l'utilisateur et le mot de passe PostgreSQL dans `src/main/resources/application.properties` (par défaut `postgres` / `postgres`). Pour un autre mot de passe, définir la variable d'environnement `DB_PASSWORD` plutôt que de l'écrire dans le fichier.
3. Ouvrir le dossier `backend` dans IntelliJ IDEA et lancer `SmartRecruitApplication`, ou en ligne de commande :
   ```bash
   mvn spring-boot:run
   ```
4. Tester : http://localhost:8080/api/health doit répondre `{"status":"UP", ...}`.

Les tables sont créées automatiquement par Hibernate au démarrage (`ddl-auto=update`).
