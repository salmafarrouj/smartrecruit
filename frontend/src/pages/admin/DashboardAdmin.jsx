import { useEffect, useState } from 'react'
import StatCard from '../../components/StatCard.jsx'
import { useAuth } from '../../context/AuthContext.jsx'
import { CANDIDATURES_RECUES, OFFRES, UTILISATEURS } from '../../data/mock.js'
import { adminApi } from '../../services/api.js'

const ROLES = { CANDIDAT: 'Candidat', RECRUTEUR: 'Recruteur', ADMIN: 'Administrateur' }

// Administration de démonstration (serveur injoignable)
function AdminDemo() {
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

// Administration réelle : comptes (AB#28) et statistiques de la plateforme (AB#29)
function EspaceAdmin() {
  const { session } = useAuth()
  const [utilisateurs, setUtilisateurs] = useState([])
  const [stats, setStats] = useState(null)
  const [filtreRole, setFiltreRole] = useState('')
  const [recherche, setRecherche] = useState('')
  const [erreur, setErreur] = useState('')
  const [chargement, setChargement] = useState(true)

  const chargerStats = () => adminApi.statistiques().then(setStats).catch(() => {})

  useEffect(() => {
    adminApi.utilisateurs()
      .then(setUtilisateurs)
      .catch((err) => setErreur(`Impossible de charger les comptes : ${err.message}`))
      .finally(() => setChargement(false))
    chargerStats()
  }, [])

  const basculer = async (u) => {
    setErreur('')
    try {
      const misAJour = await adminApi.changerActif(u.id, !u.actif)
      setUtilisateurs(utilisateurs.map((x) => (x.id === misAJour.id ? misAJour : x)))
      chargerStats()
    } catch (err) {
      setErreur(err.message)
    }
  }

  const motCle = recherche.trim().toLowerCase()
  const liste = utilisateurs.filter((u) =>
    (!filtreRole || u.role === filtreRole) &&
    (!motCle || `${u.prenom} ${u.nom}`.toLowerCase().includes(motCle) || u.email.toLowerCase().includes(motCle)),
  )

  return (
    <>
      <div className="entete-page">
        <div>
          <h1>Administration</h1>
          <p className="muted">Gestion des comptes et statistiques de la plateforme.</p>
        </div>
      </div>

      <div className="grille-stats">
        <StatCard libelle="Candidats" valeur={stats ? stats.candidats : '—'} />
        <StatCard libelle="Recruteurs" valeur={stats ? stats.recruteurs : '—'} />
        <StatCard libelle="Offres publiées" valeur={stats ? stats.offres : '—'} />
        <StatCard libelle="Candidatures" valeur={stats ? stats.candidatures : '—'} />
      </div>

      {erreur && <div className="alerte alerte-erreur" style={{ marginBottom: 16 }}>{erreur}</div>}

      <div className="carte">
        <h2>Comptes utilisateurs{stats ? ` (${stats.comptesDesactives} désactivé·s)` : ''}</h2>
        <div className="filtres" style={{ gridTemplateColumns: '2fr 1fr' }}>
          <input placeholder="Rechercher par nom ou email" value={recherche} onChange={(e) => setRecherche(e.target.value)} />
          <select value={filtreRole} onChange={(e) => setFiltreRole(e.target.value)}>
            <option value="">Tous les rôles</option>
            <option value="CANDIDAT">Candidats</option>
            <option value="RECRUTEUR">Recruteurs</option>
            <option value="ADMIN">Administrateurs</option>
          </select>
        </div>
        <div className="tableau-defilant">
          <table className="tableau">
            <thead><tr><th>Nom</th><th>Email</th><th>Rôle</th><th>Inscrit le</th><th>État</th><th></th></tr></thead>
            <tbody>
              {chargement && <tr><td colSpan="6" className="vide">Chargement…</td></tr>}
              {liste.map((u) => (
                <tr key={u.id}>
                  <td><strong>{u.prenom} {u.nom}</strong></td>
                  <td>{u.email}</td>
                  <td><span className="badge badge-role">{ROLES[u.role]}</span></td>
                  <td>{u.dateCreation ? new Date(u.dateCreation).toLocaleDateString('fr-FR') : '—'}</td>
                  <td><span className={`badge ${u.actif ? 'badge-actif' : 'badge-inactif'}`}>{u.actif ? 'Actif' : 'Désactivé'}</span></td>
                  <td>
                    {u.email !== session.email && (
                      <button className={`btn-petit ${u.actif ? 'btn-danger' : 'btn-secondaire'}`} onClick={() => basculer(u)}>
                        {u.actif ? 'Désactiver' : 'Réactiver'}
                      </button>
                    )}
                  </td>
                </tr>
              ))}
              {!chargement && liste.length === 0 && <tr><td colSpan="6" className="vide">Aucun utilisateur trouvé.</td></tr>}
            </tbody>
          </table>
        </div>
      </div>
    </>
  )
}

export default function DashboardAdmin() {
  const { modeDemo } = useAuth()
  return modeDemo ? <AdminDemo /> : <EspaceAdmin />
}
