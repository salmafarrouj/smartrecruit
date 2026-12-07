import { createContext, useContext, useState } from 'react'

// Contexte d'authentification : garde le token JWT et le rôle de l'utilisateur connecté.
// La connexion réelle à l'API sera branchée au sprint 3.

const AuthContext = createContext(null)

function lireSession() {
  try {
    const brut = localStorage.getItem('smartrecruit_session')
    return brut ? JSON.parse(brut) : null
  } catch {
    return null
  }
}

export function AuthProvider({ children }) {
  const [session, setSession] = useState(lireSession)

  const login = (token, role, email) => {
    const s = { token, role, email }
    localStorage.setItem('smartrecruit_session', JSON.stringify(s))
    setSession(s)
  }

  const logout = () => {
    localStorage.removeItem('smartrecruit_session')
    setSession(null)
  }

  return (
    <AuthContext.Provider value={{ session, login, logout }}>
      {children}
    </AuthContext.Provider>
  )
}

export function useAuth() {
  return useContext(AuthContext)
}
