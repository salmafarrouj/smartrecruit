import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext.jsx'
import { COMPTES_DEMO } from '../data/mock.js'
import { authApi } from '../services/api.js'

const ESPACE = { CANDIDAT: '/candidat', RECRUTEUR: '/recruteur', ADMIN: '/admin' }

export default function LoginPage() {
  const { connecter } = useAuth()
  const navigate = useNavigate()
  const [email, setEmail] = useState('')
  const [motDePasse, setMotDePasse] = useState('')
  const [erreur, setErreur] = useState('')
  const [envoi, setEnvoi] = useState(false)

  const envoyer = async (e) => {
    e.preventDefault()
    setErreur('')
    setEnvoi(true)
    try {
      // AB#12 : connexion par l'API, qui renvoie un jeton JWT
      const reponse = await authApi.login(email, motDePasse)
      connecter(reponse)
      navigate(ESPACE[reponse.utilisateur.role])
    } catch (err) {
      if (err instanceof TypeError) {
        // Serveur injoignable : connexion de démonstration avec les comptes de la maquette
        const compte = COMPTES_DEMO.find((c) => c.email === email && c.motDePasse === motDePasse)
        if (!compte) {
          setErreur('Serveur injoignable. Seuls les comptes de démonstration fonctionnent hors ligne.')
          return
        }
        const [prenom, ...nom] = compte.nom.split(' ')
        connecter({ token: 'token-demo', utilisateur: { role: compte.role, email: compte.email, prenom, nom: nom.join(' ') } })
        navigate(ESPACE[compte.role])
      } else {
        setErreur(err.message || 'Email ou mot de passe incorrect.')
      }
    } finally {
      setEnvoi(false)
    }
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
          <button type="submit" disabled={envoi}>{envoi ? 'Connexion…' : 'Se connecter'}</button>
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
