import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { useAuth } from '../context/AuthContext.jsx'
import { CANDIDATURES_CANDIDAT, trouverOffre } from '../data/mock.js'
import { candidatApi, offresApi } from '../services/api.js'

export default function OffreDetailPage() {
  const { id } = useParams()
  const { session, modeDemo } = useAuth()
  const [offre, setOffre] = useState(null)
  const [chargement, setChargement] = useState(true)
  const [demo, setDemo] = useState(false)
  const estCandidat = session?.role === 'CANDIDAT'
  const vraiCompte = estCandidat && !modeDemo
  const [dejaPostule, setDejaPostule] = useState(
    () => estCandidat && modeDemo && CANDIDATURES_CANDIDAT.some((c) => c.offreId === Number(id)),
  )
  const [lettre, setLettre] = useState('')
  const [envoi, setEnvoi] = useState(false)
  const [message, setMessage] = useState(null)

  // Le candidat a-t-il déjà postulé ? (évite la double candidature)
  useEffect(() => {
    if (!vraiCompte) return
    candidatApi.mesCandidatures()
      .then((liste) => setDejaPostule(liste.some((c) => c.offreId === Number(id))))
      .catch(() => {})
  }, [id, vraiCompte])

  // AB#19 : détail de l'offre lu dans la base (GET /api/offres/{id})
  useEffect(() => {
    offresApi.detail(id)
      .then((o) => { setOffre(o); setDemo(false) })
      .catch((err) => {
        if (err instanceof TypeError) {
          setOffre(trouverOffre(id) || null) // serveur injoignable : offre d'exemple
          setDemo(true)
        } else {
          setOffre(null) // 404 : l'offre n'existe pas
        }
      })
      .finally(() => setChargement(false))
  }, [id])

  if (chargement) return <div className="carte vide">Chargement de l'offre…</div>

  if (!offre) {
    return <div className="carte vide">Cette offre n'existe pas. <Link to="/offres" className="btn-lien">Retour aux offres</Link></div>
  }

  // AB#22 : postuler (POST /api/offres/{id}/candidatures) ; le score de matching est calculé par l'IA
  const postuler = async () => {
    setMessage(null)
    if (dejaPostule) {
      setMessage({ type: 'erreur', texte: 'Vous avez déjà postulé à cette offre.' })
      return
    }
    if (!vraiCompte || demo) {
      setDejaPostule(true)
      setMessage({ type: 'succes', texte: 'Candidature envoyée – statut : En attente (mode démonstration).' })
      return
    }
    setEnvoi(true)
    try {
      await candidatApi.postuler(id, lettre)
      setDejaPostule(true)
      setMessage({ type: 'succes', texte: 'Candidature envoyée – statut : En attente. Suivez-la dans « Mon espace ».' })
    } catch (err) {
      setMessage({ type: 'erreur', texte: err.message })
      if (err.status === 409) setDejaPostule(true)
    } finally {
      setEnvoi(false)
    }
  }

  return (
    <>
      <p><Link to="/offres" className="btn-lien">← Retour aux offres</Link></p>
      <div className="grille-2">
        <div className="carte">
          <h1>{offre.titre}</h1>
          <div className="muted">{offre.entreprise || 'Entreprise non renseignée'}</div>
          <div className="infos">
            <span>📍 {offre.localisation}</span>
            <span>📄 {offre.typeContrat}</span>
            <span>🎓 {offre.experienceRequise === 0 ? 'Débutant accepté' : `${offre.experienceRequise} an(s) d'expérience`}</span>
          </div>
          <h2>Description du poste</h2>
          <p>{offre.description}</p>
          <h2>Compétences demandées</h2>
          <div className="tags">{offre.competences.map((c) => <span key={c} className="tag">{c}</span>)}</div>
        </div>

        <div>
          <div className="carte">
            <dl className="definition">
              <dt>Publiée le</dt><dd>{new Date(offre.datePublication).toLocaleDateString('fr-FR')}</dd>
              <dt>Date limite</dt><dd>{new Date(offre.dateLimite).toLocaleDateString('fr-FR')}</dd>
              <dt>Contrat</dt><dd>{offre.typeContrat}</dd>
            </dl>
            <div style={{ marginTop: 20 }}>
              {!session && (
                <Link to="/login" className="btn" style={{ width: '100%' }}>Se connecter pour postuler</Link>
              )}
              {estCandidat && !dejaPostule && (
                <>
                  <label className="formulaire" style={{ marginBottom: 10 }}>Lettre de motivation (facultative)
                    <textarea value={lettre} onChange={(e) => setLettre(e.target.value)} rows={4} maxLength={5000} />
                  </label>
                  <button style={{ width: '100%' }} onClick={postuler} disabled={envoi}>{envoi ? 'Envoi…' : 'Postuler'}</button>
                  <p className="muted" style={{ marginTop: 8 }}>Pensez à importer votre CV dans « Mon espace » : l'IA en extrait vos compétences.</p>
                </>
              )}
              {estCandidat && dejaPostule && !message && (
                <div className="alerte alerte-info">Vous avez déjà postulé à cette offre.</div>
              )}
              {session && session.role !== 'CANDIDAT' && (
                <p className="muted">Seuls les candidats peuvent postuler.</p>
              )}
            </div>
            {message && (
              <div className={`alerte alerte-${message.type}`} style={{ marginTop: 14 }}>{message.texte}</div>
            )}
          </div>
        </div>
      </div>
    </>
  )
}
