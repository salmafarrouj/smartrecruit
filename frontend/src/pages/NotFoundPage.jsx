import { Link } from 'react-router-dom'

export default function NotFoundPage() {
  return (
    <div className="carte vide">
      <h1>Page introuvable</h1>
      <p>Cette page n'existe pas.</p>
      <Link to="/offres" className="btn">Voir les offres</Link>
    </div>
  )
}
