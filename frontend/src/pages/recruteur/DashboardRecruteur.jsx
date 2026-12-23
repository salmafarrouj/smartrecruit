import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { useAuth } from '../../context/AuthContext.jsx'
import { offresApi, recruteurApi } from '../../services/api.js'
import ScoreBar from '../../components/ScoreBar.jsx'
import StatCard from '../../components/StatCard.jsx'
import StatusBadge from '../../components/StatusBadge.jsx'
import { CANDIDATURES_RECUES, OFFRES, STATUTS } from '../../data/mock.js'

// Offres du recruteur connecté (démonstration : entreprise Atlas Digital)
const MES_OFFRES = OFFRES.filter((o) => o.entreprise === 'Atlas Digital')

// Espace de démonstration (serveur injoignable) : données de la maquette
function DashboardDemo() {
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

// Espace d'un vrai recruteur : ses offres (AB#17), les candidatures reçues avec le score de matching
// (AB#23, AB#33), le changement de statut (AB#24) et les statistiques (AB#27)
function EspaceRecruteur() {
  const [offres, setOffres] = useState([])
  const [stats, setStats] = useState(null)
  const [chargement, setChargement] = useState(true)
  const [erreur, setErreur] = useState('')
  const [message, setMessage] = useState('')
  const [aSupprimer, setASupprimer] = useState(null)
  const [offreChoisie, setOffreChoisie] = useState(null)
  const [candidatures, setCandidatures] = useState([])
  const [chargementCandidatures, setChargementCandidatures] = useState(false)
  const [detail, setDetail] = useState(null)
  const [aujourdhui] = useState(() => new Date().toISOString().slice(0, 10))

  const chargerStats = () => recruteurApi.statistiques().then(setStats).catch(() => {})

  useEffect(() => {
    offresApi.mesOffres()
      .then(setOffres)
      .catch((err) => setErreur(`Impossible de charger vos offres : ${err.message}`))
      .finally(() => setChargement(false))
    chargerStats()
  }, [])

  const voirCandidatures = async (offre) => {
    setOffreChoisie(offre)
    setDetail(null)
    setChargementCandidatures(true)
    try {
      setCandidatures(await recruteurApi.candidatures(offre.id))
    } catch (err) {
      setErreur(err.message)
      setCandidatures([])
    } finally {
      setChargementCandidatures(false)
    }
  }

  const changerStatut = async (candidature, statut) => {
    setErreur('')
    try {
      const misAJour = await recruteurApi.changerStatut(candidature.id, statut)
      setCandidatures(candidatures.map((c) => (c.id === misAJour.id ? misAJour : c)))
      if (detail?.id === misAJour.id) setDetail(misAJour)
      chargerStats()
    } catch (err) {
      setErreur(`Le statut n'a pas pu être changé : ${err.message}`)
    }
  }

  const ouvrirCv = (candidature) => recruteurApi.ouvrirCv(candidature.id).catch((err) => setErreur(err.message))

  const supprimer = async (offre) => {
    setErreur('')
    setMessage('')
    try {
      await offresApi.supprimer(offre.id)
      setOffres(offres.filter((o) => o.id !== offre.id))
      if (offreChoisie?.id === offre.id) setOffreChoisie(null)
      setMessage(`« ${offre.titre} » a été supprimée.`)
      chargerStats()
    } catch (err) {
      setErreur(err.message)
    } finally {
      setASupprimer(null)
    }
  }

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
        <StatCard libelle="Offres publiées" valeur={stats ? stats.offres : offres.length} />
        <StatCard libelle="Candidatures reçues" valeur={stats ? stats.candidatures : '—'} />
        <StatCard libelle="En attente" valeur={stats ? stats.enAttente : '—'} />
        <StatCard libelle="Score moyen" valeur={stats?.scoreMoyen != null ? `${stats.scoreMoyen} %` : '—'} />
      </div>

      {message && <div className="alerte alerte-succes" style={{ marginBottom: 16 }}>{message}</div>}
      {erreur && <div className="alerte alerte-erreur" style={{ marginBottom: 16 }}>{erreur}</div>}

      <div className="carte">
        <h2>Mes offres</h2>
        <div className="tableau-defilant">
          <table className="tableau">
            <thead><tr><th>Titre</th><th>Ville</th><th>Contrat</th><th>Date limite</th><th>Candidatures</th><th></th></tr></thead>
            <tbody>
              {chargement && <tr><td colSpan="6" className="vide">Chargement…</td></tr>}
              {!chargement && offres.length === 0 && (
                <tr><td colSpan="6" className="vide">Vous n'avez pas encore publié d'offre. <Link to="/recruteur/offres/nouvelle" className="btn-lien">Publier une offre</Link></td></tr>
              )}
              {offres.map((o) => (
                <tr key={o.id}>
                  <td><Link to={`/offres/${o.id}`} className="btn-lien"><strong>{o.titre}</strong></Link></td>
                  <td>{o.localisation}</td>
                  <td>{o.typeContrat}</td>
                  <td>{o.dateLimite ? new Date(o.dateLimite).toLocaleDateString('fr-FR') : '—'}{o.dateLimite && o.dateLimite < aujourdhui && <span className="muted"> (expirée)</span>}</td>
                  <td>{o.nombreCandidatures}</td>
                  <td style={{ whiteSpace: 'nowrap' }}>
                    {aSupprimer === o.id ? (
                      <>
                        <span className="muted">Supprimer ? </span>
                        <button className="btn-petit" onClick={() => supprimer(o)}>Oui</button>{' '}
                        <button className="btn-secondaire btn-petit" onClick={() => setASupprimer(null)}>Non</button>
                      </>
                    ) : (
                      <>
                        <button className="btn-petit" onClick={() => voirCandidatures(o)}>Candidatures</button>{' '}
                        <Link to={`/recruteur/offres/${o.id}/modifier`} className="btn btn-secondaire btn-petit">Modifier</Link>{' '}
                        <button className="btn-danger btn-petit" onClick={() => setASupprimer(o.id)}>Supprimer</button>
                      </>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      <div className="carte">
        <h2>Candidatures reçues{offreChoisie ? ` – ${offreChoisie.titre}` : ''}</h2>
        {!offreChoisie ? (
          <div className="vide">Cliquez sur « Candidatures » à côté d'une offre pour voir les candidats.</div>
        ) : (
          <>
            <p className="muted">Classées par score de matching. Le score est une aide à la décision : c'est vous qui décidez.</p>
            {chargementCandidatures ? (
              <div className="vide">Chargement…</div>
            ) : candidatures.length === 0 ? (
              <div className="vide">Aucune candidature pour cette offre.</div>
            ) : (
              <div className="tableau-defilant">
                <table className="tableau">
                  <thead><tr><th>Candidat</th><th>Date</th><th>Score de matching</th><th>Statut</th><th>Changer le statut</th><th></th></tr></thead>
                  <tbody>
                    {candidatures.map((c) => (
                      <tr key={c.id}>
                        <td><strong>{c.candidat}</strong><div className="muted">{c.email}</div></td>
                        <td>{new Date(c.datePostulation).toLocaleDateString('fr-FR')}</td>
                        <td>{c.score != null ? <ScoreBar score={c.score} /> : '—'}</td>
                        <td><StatusBadge statut={c.statut} /></td>
                        <td>
                          <select value={c.statut} onChange={(e) => changerStatut(c, e.target.value)}>
                            {Object.entries(STATUTS).map(([k, v]) => <option key={k} value={k}>{v}</option>)}
                          </select>
                        </td>
                        <td style={{ whiteSpace: 'nowrap' }}>
                          <button className="btn-lien" onClick={() => setDetail(c)}>Détail IA</button>
                          {c.aUnCv && <> · <button className="btn-lien" onClick={() => ouvrirCv(c)}>CV</button></>}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </>
        )}
      </div>

      {detail && (
        <div className="carte">
          <div className="entete-page" style={{ marginBottom: 12 }}>
            <h2 style={{ margin: 0 }}>Analyse IA – {detail.candidat}</h2>
            <button className="btn-secondaire btn-petit" onClick={() => setDetail(null)}>Fermer</button>
          </div>
          {detail.score != null && <ScoreBar score={detail.score} />}
          <p><strong>Compétences correspondantes</strong></p>
          <div className="tags">
            {detail.correspondantes.length ? detail.correspondantes.map((c) => <span key={c} className="tag tag-vert">✓ {c}</span>) : <span className="muted">Aucune</span>}
          </div>
          <p><strong>Compétences manquantes</strong></p>
          <div className="tags">
            {detail.manquantes.length ? detail.manquantes.map((c) => <span key={c} className="tag tag-rouge">✗ {c}</span>) : <span className="muted">Aucune</span>}
          </div>
          {detail.lettreMotivation && (
            <>
              <p><strong>Lettre de motivation</strong></p>
              <p style={{ whiteSpace: 'pre-line' }}>{detail.lettreMotivation}</p>
            </>
          )}
        </div>
      )}
    </>
  )
}

export default function DashboardRecruteur() {
  const { modeDemo } = useAuth()
  return modeDemo ? <DashboardDemo /> : <EspaceRecruteur />
}
