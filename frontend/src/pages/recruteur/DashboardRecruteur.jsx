import { useState } from 'react'
import { Link } from 'react-router-dom'
import ScoreBar from '../../components/ScoreBar.jsx'
import StatCard from '../../components/StatCard.jsx'
import StatusBadge from '../../components/StatusBadge.jsx'
import { CANDIDATURES_RECUES, OFFRES, STATUTS } from '../../data/mock.js'

// Offres du recruteur connecté (démonstration : entreprise Atlas Digital)
const MES_OFFRES = OFFRES.filter((o) => o.entreprise === 'Atlas Digital')

export default function DashboardRecruteur() {
  const [candidatures, setCandidatures] = useState(CANDIDATURES_RECUES)
  const [offreChoisie, setOffreChoisie] = useState(MES_OFFRES[0].id)
  const [detail, setDetail] = useState(null)

  const candidaturesOffre = candidatures
    .filter((c) => c.offreId === offreChoisie)
    .sort((a, b) => b.score - a.score)

  const changerStatut = (id, statut) => {
    // Sera relié à PATCH /api/candidatures/{id}/statut
    setCandidatures(candidatures.map((c) => (c.id === id ? { ...c, statut } : c)))
  }

  const scoreMoyen = Math.round(candidatures.reduce((s, c) => s + c.score, 0) / candidatures.length)

  return (
    <>
      <div className="entete-page">
        <div>
          <h1>Espace recruteur</h1>
          <p className="muted">Gérez vos offres et les candidatures reçues.</p>
        </div>
        <Link to="/recruteur/offres/nouvelle" className="btn">+ Publier une offre</Link>
      </div>

      <div className="grille-stats">
        <StatCard libelle="Offres publiées" valeur={MES_OFFRES.length} />
        <StatCard libelle="Candidatures reçues" valeur={candidatures.length} />
        <StatCard libelle="En attente" valeur={candidatures.filter((c) => c.statut === 'EN_ATTENTE').length} />
        <StatCard libelle="Score moyen" valeur={`${scoreMoyen} %`} />
      </div>

      <div className="carte">
        <h2>Mes offres</h2>
        <div className="tableau-defilant">
          <table className="tableau">
            <thead><tr><th>Titre</th><th>Ville</th><th>Contrat</th><th>Date limite</th><th>Candidatures</th><th></th></tr></thead>
            <tbody>
              {MES_OFFRES.map((o) => (
                <tr key={o.id}>
                  <td><strong>{o.titre}</strong></td>
                  <td>{o.localisation}</td>
                  <td>{o.typeContrat}</td>
                  <td>{new Date(o.dateLimite).toLocaleDateString('fr-FR')}</td>
                  <td>{candidatures.filter((c) => c.offreId === o.id).length}</td>
                  <td><button className="btn-secondaire btn-petit" onClick={() => setOffreChoisie(o.id)}>Voir les candidatures</button></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      <div className="carte">
        <h2>Candidatures – {OFFRES.find((o) => o.id === offreChoisie).titre}</h2>
        <p className="muted">Classées par score de matching. Le score est une aide à la décision : c'est vous qui décidez.</p>
        {candidaturesOffre.length === 0 ? (
          <div className="vide">Aucune candidature pour cette offre.</div>
        ) : (
          <div className="tableau-defilant">
            <table className="tableau">
              <thead><tr><th>Candidat</th><th>Date</th><th>Score de matching</th><th>Statut</th><th>Changer le statut</th><th></th></tr></thead>
              <tbody>
                {candidaturesOffre.map((c) => (
                  <tr key={c.id}>
                    <td><strong>{c.candidat}</strong></td>
                    <td>{new Date(c.datePostulation).toLocaleDateString('fr-FR')}</td>
                    <td><ScoreBar score={c.score} /></td>
                    <td><StatusBadge statut={c.statut} /></td>
                    <td>
                      <select value={c.statut} onChange={(e) => changerStatut(c.id, e.target.value)}>
                        {Object.entries(STATUTS).map(([k, v]) => <option key={k} value={k}>{v}</option>)}
                      </select>
                    </td>
                    <td><button className="btn-lien" onClick={() => setDetail(c)}>Détail</button></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {detail && (
        <div className="carte">
          <div className="entete-page" style={{ marginBottom: 12 }}>
            <h2 style={{ margin: 0 }}>Analyse IA – {detail.candidat}</h2>
            <button className="btn-secondaire btn-petit" onClick={() => setDetail(null)}>Fermer</button>
          </div>
          <ScoreBar score={detail.score} />
          <p><strong>Compétences correspondantes</strong></p>
          <div className="tags">{detail.correspondantes.map((c) => <span key={c} className="tag tag-vert">✓ {c}</span>)}</div>
          <p><strong>Compétences manquantes</strong></p>
          <div className="tags">
            {detail.manquantes.length ? detail.manquantes.map((c) => <span key={c} className="tag tag-rouge">✗ {c}</span>) : <span className="muted">Aucune</span>}
          </div>
        </div>
      )}
    </>
  )
}
