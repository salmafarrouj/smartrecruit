import { useState } from 'react'
import StatCard from '../../components/StatCard.jsx'
import { CANDIDATURES_RECUES, OFFRES, UTILISATEURS } from '../../data/mock.js'

const ROLES = { CANDIDAT: 'Candidat', RECRUTEUR: 'Recruteur', ADMIN: 'Administrateur' }

export default function DashboardAdmin() {
  const [utilisateurs, setUtilisateurs] = useState(UTILISATEURS)
  const [filtreRole, setFiltreRole] = useState('')
  const [recherche, setRecherche] = useState('')

  const basculer = (id) => {
    // Sera relié à PATCH /api/admin/utilisateurs/{id}/actif
    setUtilisateurs(utilisateurs.map((u) => (u.id === id ? { ...u, actif: !u.actif } : u)))
  }

  const motCle = recherche.trim().toLowerCase()
  const liste = utilisateurs.filter((u) =>
    (!filtreRole || u.role === filtreRole) &&
    (!motCle || u.nom.toLowerCase().includes(motCle) || u.email.toLowerCase().includes(motCle)),
  )

  const candidats = utilisateurs.filter((u) => u.role === 'CANDIDAT').length
  const recruteurs = utilisateurs.filter((u) => u.role === 'RECRUTEUR').length

  return (
    <>
      <div className="entete-page">
        <div>
          <h1>Administration</h1>
          <p className="muted">Gestion des comptes et statistiques de la plateforme.</p>
        </div>
      </div>

      <div className="grille-stats">
        <StatCard libelle="Candidats" valeur={candidats} />
        <StatCard libelle="Recruteurs" valeur={recruteurs} />
        <StatCard libelle="Offres publiées" valeur={OFFRES.length} />
        <StatCard libelle="Candidatures" valeur={CANDIDATURES_RECUES.length} />
      </div>

      <div className="carte">
        <h2>Comptes utilisateurs</h2>
        <div className="filtres" style={{ gridTemplateColumns: '2fr 1fr' }}>
          <input placeholder="Rechercher par nom ou email" value={recherche} onChange={(e) => setRecherche(e.target.value)} />
          <select value={filtreRole} onChange={(e) => setFiltreRole(e.target.value)}>
            <option value="">Tous les rôles</option>
            <option value="CANDIDAT">Candidats</option>
            <option value="RECRUTEUR">Recruteurs</option>
          </select>
        </div>
        <div className="tableau-defilant">
          <table className="tableau">
            <thead><tr><th>Nom</th><th>Email</th><th>Rôle</th><th>Inscrit le</th><th>État</th><th></th></tr></thead>
            <tbody>
              {liste.map((u) => (
                <tr key={u.id}>
                  <td><strong>{u.nom}</strong></td>
                  <td>{u.email}</td>
                  <td><span className="badge badge-role">{ROLES[u.role]}</span></td>
                  <td>{new Date(u.dateCreation).toLocaleDateString('fr-FR')}</td>
                  <td><span className={`badge ${u.actif ? 'badge-actif' : 'badge-inactif'}`}>{u.actif ? 'Actif' : 'Désactivé'}</span></td>
                  <td>
                    <button className={`btn-petit ${u.actif ? 'btn-danger' : 'btn-secondaire'}`} onClick={() => basculer(u.id)}>
                      {u.actif ? 'Désactiver' : 'Réactiver'}
                    </button>
                  </td>
                </tr>
              ))}
              {liste.length === 0 && <tr><td colSpan="6" className="vide">Aucun utilisateur trouvé.</td></tr>}
            </tbody>
          </table>
        </div>
      </div>
    </>
  )
}
