import { Link } from 'react-router-dom'

// Carte résumant une offre dans la liste
export default function OffreCard({ offre }) {
  return (
    <Link to={`/offres/${offre.id}`} className="carte-offre">
      <h3>{offre.titre}</h3>
      <div className="muted">{offre.entreprise || 'Entreprise non renseignée'}</div>
      <div className="infos">
        <span>📍 {offre.localisation}</span>
        <span>📄 {offre.typeContrat}</span>
        <span>🎓 {offre.experienceRequise === 0 ? 'Débutant accepté' : `${offre.experienceRequise} an(s) d'expérience`}</span>
        <span>⏳ Jusqu'au {new Date(offre.dateLimite).toLocaleDateString('fr-FR')}</span>
      </div>
      <div className="tags">
        {offre.competences.map((c) => <span key={c} className="tag">{c}</span>)}
      </div>
    </Link>
  )
}
