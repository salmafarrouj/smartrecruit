import { Link } from 'react-router-dom'

function formaterDelaiExpiration(dateLimite) {
  if (!dateLimite) return null
  const maintenant = new Date()
  const limite = new Date(dateLimite)
  const debutAujourdhui = new Date(maintenant.getFullYear(), maintenant.getMonth(), maintenant.getDate())
  const finLimite = new Date(limite.getFullYear(), limite.getMonth(), limite.getDate())
  const diffJours = Math.round((finLimite - debutAujourdhui) / (1000 * 60 * 60 * 24))

  if (diffJours < 0) {
    return { libelle: 'Offre expirée', classe: 'tag-rouge' }
  }
  if (diffJours === 0) {
    return { libelle: "Expire aujourd'hui", classe: 'tag-rouge' }
  }
  return { libelle: `Expire dans ${diffJours} jour${diffJours > 1 ? 's' : ''}`, classe: '' }
}

// Carte résumant une offre dans la liste
export default function OffreCard({ offre }) {
  const expiration = formaterDelaiExpiration(offre.dateLimite)

  return (
    <Link to={`/offres/${offre.id}`} className="carte-offre">
      <h3>{offre.titre}</h3>
      <div className="muted">{offre.entreprise || 'Entreprise non renseignée'}</div>
      <div className="infos">
        <span>📍 {offre.localisation}</span>
        <span>📄 {offre.typeContrat}</span>
        <span>🎓 {offre.experienceRequise === 0 ? 'Débutant accepté' : `${offre.experienceRequise} an(s) d'expérience`}</span>
        {offre.dateLimite && <span>⏳ Jusqu'au {new Date(offre.dateLimite).toLocaleDateString('fr-FR')}</span>}
        {expiration && <span className={expiration.classe ? `tag ${expiration.classe}` : ''}>⏰ {expiration.libelle}</span>}
      </div>
      <div className="tags">
        {offre.competences.map((c) => <span key={c} className="tag">{c}</span>)}
      </div>
    </Link>
  )
}
