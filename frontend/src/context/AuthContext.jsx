import { createContext, useContext, useState } from 'react'

// Contexte d'authentification : garde le jeton JWT et le profil de l'utilisateur connecté.

const AuthContext = createContext(null)
const CLE = 'smartrecruit_session'

// Lit la date d'expiration écrite dans le jeton JWT (partie centrale, encodée en base64url)
function estExpire(token) {
  try {
    const charge = JSON.parse(atob(token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')))
    return typeof charge.exp === 'number' && charge.exp * 1000 < Date.now()
  } catch {
    return false // jeton de démonstration : pas de date d'expiration
  }
}

function lireSession() {
  try {
    const s = JSON.parse(localStorage.getItem(CLE))
    if (!s?.token || estExpire(s.token)) {
      localStorage.removeItem(CLE)
      return null
    }
    return s
  } catch {
    return null
  }
}

export function AuthProvider({ children }) {
  const [session, setSession] = useState(lireSession)

  // reponse = { token, utilisateur } renvoyé par POST /api/auth/login ou /api/auth/register
  const connecter = ({ token, utilisateur }) => {
    const s = {
      token,
      role: utilisateur.role,
      email: utilisateur.email,
      prenom: utilisateur.prenom,
      nom: utilisateur.nom,
    }
    localStorage.setItem(CLE, JSON.stringify(s))
    setSession(s)
  }

  const mettreAJour = (utilisateur) => {
    const s = { ...session, prenom: utilisateur.prenom, nom: utilisateur.nom }
    localStorage.setItem(CLE, JSON.stringify(s))
    setSession(s)
  }

  const logout = () => {
    localStorage.removeItem(CLE)
    setSession(null)
  }

  const modeDemo = session?.token === 'token-demo'

  return (
    <AuthContext.Provider value={{ session, connecter, mettreAJour, logout, modeDemo }}>
      {children}
    </AuthContext.Provider>
  )
}

export function useAuth() {
  return useContext(AuthContext)
}
