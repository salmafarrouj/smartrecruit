import { Link, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext.jsx'

const ESPACE = { CANDIDAT: '/candidat', RECRUTEUR: '/recruteur', ADMIN: '/admin' }

export default function Navbar() {
  const { session, logout } = useAuth()
  const navigate = useNavigate()

  const deconnexion = () => {
    logout()
    navigate('/login')
  }

  return (
    <header className="navbar">
      <Link to="/" className="logo">SmartRecruit</Link>
      <nav>
        <Link to="/offres">Offres</Link>
        {session ? (
          <>
            <Link to={ESPACE[session.role] || '/'}>Mon espace</Link>
            <button onClick={deconnexion}>Se déconnecter</button>
          </>
        ) : (
          <>
            <Link to="/login">Connexion</Link>
            <Link to="/register">Inscription</Link>
          </>
        )}
      </nav>
    </header>
  )
}
