# Front-end – React.js

Interface web de SmartRecruit (React + Vite + React Router).

## Structure

```
src/
├── main.jsx           # Point d'entrée
├── App.jsx            # Routes de l'application
├── components/        # Navbar, ProtectedRoute (accès selon le rôle)
├── context/           # AuthContext : token JWT et rôle de l'utilisateur
├── services/          # api.js : appels à l'API Spring Boot
└── pages/
    ├── LoginPage, RegisterPage, OffresPage, OffreDetailPage
    ├── candidat/      # Espace candidat
    ├── recruteur/     # Espace recruteur, publication d'offre
    └── admin/         # Espace administrateur
```

## Lancer le projet

```bash
npm install
cp .env.example .env     # adresse de l'API
npm run dev
```

L'application s'ouvre sur http://localhost:5173.
