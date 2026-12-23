import { Link, NavLink, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext.jsx'

// Liens affichés selon le rôle de l'utilisateur connecté
const LIENS = {
  CANDIDAT: [{ to: '/candidat', texte: 'Mon espace' }],
  RECRUTEUR: [
    { to: '/recruteur', texte: 'Mon espace' },
    { to: '/recruteur/offres/nouvelle', texte: 'Publier une offre' },
  ],
  ADMIN: [{ to: '/admin', texte: 'Administration' }],
}

export default function Navbar() {
  const { session, logout } = useAuth()
  const navigate = useNavigate()

  const deconnexion = () => {
    logout()
    navigate('/login')
  }

  return (
    <header className="navbar">
      <Link to="/" className="logo">Smart<span>Recruit</span></Link>
      <nav>
        <NavLink to="/offres" end>Offres</NavLink>
        {session ? (
          <>
            {(LIENS[session.role] || []).map((l) => (
              <NavLink key={l.to} to={l.to} end>{l.texte}</NavLink>
            ))}
            <span className="utilisateur" title={session.email}>{session.prenom ? `${session.prenom} ${session.nom}` : session.email}</span>
            <button className="btn-secondaire btn-petit" onClick={deconnexion}>Se déconnecter</button>
          </>
        ) : (
          <>
            <NavLink to="/login">Connexion</NavLink>
            <Link to="/register" className="btn btn-petit">Inscription</Link>
          </>
        )}
      </nav>
    </header>
  )
}
