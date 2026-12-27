# Carte du projet SmartRecruit (lue par l'agent)

Plateforme de recrutement : candidats, recruteurs, administrateurs. Textes de l'interface en français.

## Front-end : `frontend/` (React 19 + Vite, sans TypeScript)
- `src/services/api.js` : tous les appels HTTP (`apiFetch`, `authApi`, `offresApi`, `candidatApi`, `recruteurApi`, `adminApi`).
- `src/context/AuthContext.jsx` : session `{token, role, email, prenom, nom}` ; `modeDemo` vrai si le serveur est injoignable.
- `src/data/mock.js` : données de démonstration utilisées en `modeDemo`. Toute nouvelle donnée affichée doit garder un comportement correct en mode démo.
- `src/pages/` : `OffresPage.jsx`, `OffreDetailPage.jsx`, `candidat/DashboardCandidat.jsx`, `recruteur/DashboardRecruteur.jsx`, `recruteur/PublierOffre.jsx`, `admin/DashboardAdmin.jsx`.
- `src/components/` : `OffreCard.jsx`, `StatCard.jsx`, `ScoreBar.jsx`, `StatusBadge.jsx`, `Navbar.jsx`, `ProtectedRoute.jsx`.
- Styles : `src/index.css` (classes `carte`, `btn`, `btn-petit`, `btn-secondaire`, `btn-danger`, `tag`, `tag-vert`, `tag-rouge`, `muted`, `alerte alerte-succes|alerte-erreur|alerte-info`, `tableau`, `grille-stats`).
- Qualité : `npm run lint` (oxlint, règles React : pas de setState directement dans un useEffect, pas de valeur impure comme `Date.now()` pendant le rendu → utiliser `useState(() => ...)`), puis `npm run build`.

## Back-end : `backend/` (Spring Boot 3.5, Java 17, Lombok, JPA, PostgreSQL)
Paquet `com.codevision.smartrecruit` :
- `entity/` : `Utilisateur` (héritage JOINED : `Candidat`, `Recruteur`, `Administrateur`), `Offre`, `Candidature` (statuts `EN_ATTENTE`, `EN_COURS_ANALYSE`, `PRESELECTIONNEE`, `ENTRETIEN`, `ACCEPTEE`, `REFUSEE`), `CV`.
- `repository/` : interfaces Spring Data JPA.
- `dto/` : records Java (`OffreRequest`, `OffreResponse`, …).
- `service/` : logique métier (`OffreService`, `CandidatureService`, `CvService`, `StatistiquesService`, `AuthService`, `ProfilService`).
- `controller/` : REST sous `/api` (`OffreController`, `CandidatController`, `RecruteurController`, `AdminController`, `AuthController`, `ProfilController`).
- `config/SecurityConfig.java` : règles d'accès par rôle (JWT).
- `ia/` : détection de compétences et score de matching.
- Tests JUnit 5 + Mockito dans `src/test/java/...` (`mvn test`). Toute nouvelle logique métier doit avoir un test.

## Module IA : `ia-module/` (Python, FastAPI)
- `app.py` (routes `/health`, `/matching`, `/analyse`), `matching.py`, `competences.py`. Tests pytest `test_*.py`.

## Règles
- Changements minimaux et ciblés, dans le style existant (noms en français).
- Pas de nouvelle dépendance (pom.xml et package.json ne sont pas modifiables par l'agent).
- Ne jamais écrire de mot de passe, de clé ou de secret dans le code.
