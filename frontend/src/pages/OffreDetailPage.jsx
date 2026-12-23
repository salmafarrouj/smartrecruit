import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { useAuth } from '../context/AuthContext.jsx'
import { CANDIDATURES_CANDIDAT, trouverOffre } from '../data/mock.js'
import { offresApi } from '../services/api.js'

export default function OffreDetailPage() {
  const { id } = useParams()
  const { session, modeDemo } = useAuth()
  const [offre, setOffre] = useState(null)
  const [chargement, setChargement] = useState(true)
  const [demo, setDemo] = useState(false)
  const dejaPostule = CANDIDATURES_CANDIDAT.some((c) => c.offreId === Number(id))
  const [message, setMessage] = useState(null)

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

  const postuler = () => {
    // Sera relié à POST /api/offres/{id}/candidatures (sprint 5, AB#22)
    if (!demo && !modeDemo) {
      setMessage({ type: 'info', texte: 'La candidature en ligne arrive au sprint 5 (postuler à une offre).' })
      return
    }
    if (dejaPostule) {
      setMessage({ type: 'erreur', texte: 'Vous avez déjà postulé à cette offre.' })
    } else {
      setMessage({ type: 'succes', texte: 'Candidature envoyée – statut : En attente.' })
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
              {session?.role === 'CANDIDAT' && (
                <button style={{ width: '100%' }} onClick={postuler}>Postuler</button>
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
