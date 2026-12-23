import { Routes, Route, Navigate } from 'react-router-dom'
import Navbar from './components/Navbar.jsx'
import ProtectedRoute from './components/ProtectedRoute.jsx'

import LoginPage from './pages/LoginPage.jsx'
import RegisterPage from './pages/RegisterPage.jsx'
import OffresPage from './pages/OffresPage.jsx'
import OffreDetailPage from './pages/OffreDetailPage.jsx'
import NotFoundPage from './pages/NotFoundPage.jsx'

import DashboardCandidat from './pages/candidat/DashboardCandidat.jsx'
import DashboardRecruteur from './pages/recruteur/DashboardRecruteur.jsx'
import PublierOffre from './pages/recruteur/PublierOffre.jsx'
import DashboardAdmin from './pages/admin/DashboardAdmin.jsx'

export default function App() {
  return (
    <>
      <Navbar />
      <main className="container">
        <Routes>
          {/* Pages publiques */}
          <Route path="/" element={<Navigate to="/offres" replace />} />
          <Route path="/login" element={<LoginPage />} />
          <Route path="/register" element={<RegisterPage />} />
          <Route path="/offres" element={<OffresPage />} />
          <Route path="/offres/:id" element={<OffreDetailPage />} />

          {/* Candidat */}
          <Route element={<ProtectedRoute roles={['CANDIDAT']} />}>
            <Route path="/candidat" element={<DashboardCandidat />} />
          </Route>

          {/* Recruteur */}
          <Route element={<ProtectedRoute roles={['RECRUTEUR']} />}>
            <Route path="/recruteur" element={<DashboardRecruteur />} />
            <Route path="/recruteur/offres/nouvelle" element={<PublierOffre />} />
            <Route path="/recruteur/offres/:id/modifier" element={<PublierOffre />} />
          </Route>

          {/* Administrateur */}
          <Route element={<ProtectedRoute roles={['ADMIN']} />}>
            <Route path="/admin" element={<DashboardAdmin />} />
          </Route>

          <Route path="*" element={<NotFoundPage />} />
        </Routes>
      </main>
    </>
  )
}
