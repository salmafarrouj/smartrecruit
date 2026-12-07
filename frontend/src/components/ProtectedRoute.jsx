import { Navigate, Outlet } from 'react-router-dom'
import { useAuth } from '../context/AuthContext.jsx'

// Protège les pages selon le rôle (CANDIDAT, RECRUTEUR, ADMIN)
export default function ProtectedRoute({ roles }) {
  const { session } = useAuth()

  if (!session) return <Navigate to="/login" replace />
  if (roles && !roles.includes(session.role)) return <Navigate to="/" replace />

  return <Outlet />
}
