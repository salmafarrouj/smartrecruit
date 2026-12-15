import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext.jsx'
import { COMPTES_DEMO } from '../data/mock.js'

const ESPACE = { CANDIDAT: '/candidat', RECRUTEUR: '/recruteur', ADMIN: '/admin' }

export default function LoginPage() {
  const { login } = useAuth()
  const navigate = useNavigate()
  const [email, setEmail] = useState('')
  const [motDePasse, setMotDePasse] = useState('')
  const [erreur, setErreur] = useState('')

  const envoyer = (e) => {
    e.preventDefault()
    // Connexion de démonstration : sera remplacée par authApi.login (sprint authentification)
    const compte = COMPTES_DEMO.find((c) => c.email === email && c.motDePasse === motDePasse)
    if (!compte) {
      setErreur('Email ou mot de passe incorrect.')
      return
    }
    login('token-demo', compte.role, compte.email)
    navigate(ESPACE[compte.role])
  }

  const remplir = (compte) => {
    setEmail(compte.email)
    setMotDePasse(compte.motDePasse)
    setErreur('')
  }

  return (
    <div className="auth">
      <div className="carte">
        <h1>Connexion</h1>
        <p className="muted">Accédez à votre espace SmartRecruit.</p>
        <form className="formulaire" onSubmit={envoyer}>
          <label>Email
            <input type="email" value={email} onChange={(e) => setEmail(e.target.value)} placeholder="nom@exemple.com" required />
          </label>
          <label>Mot de passe
            <input type="password" value={motDePasse} onChange={(e) => setMotDePasse(e.target.value)} required />
          </label>
          {erreur && <div className="alerte alerte-erreur">{erreur}</div>}
          <button type="submit">Se connecter</button>
        </form>
        <p className="muted">Pas encore de compte ? <Link to="/register" className="btn-lien">Créer un compte</Link></p>

        <div className="comptes-demo muted">
          Comptes de démonstration (mot de passe : <strong>demo</strong>) :
          <div>
            {COMPTES_DEMO.map((c) => (
              <button key={c.email} type="button" className="btn-secondaire btn-petit" onClick={() => remplir(c)}>
                {c.role === 'ADMIN' ? 'Administrateur' : c.role === 'RECRUTEUR' ? 'Recruteur' : 'Candidat'}
              </button>
            ))}
          </div>
        </div>
      </div>
    </div>
  )
}
