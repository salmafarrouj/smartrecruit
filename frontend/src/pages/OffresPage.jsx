import { useState } from 'react'
import OffreCard from '../components/OffreCard.jsx'
import { OFFRES, TYPES_CONTRAT } from '../data/mock.js'

const VILLES = [...new Set(OFFRES.map((o) => o.localisation))]

export default function OffresPage() {
  const [recherche, setRecherche] = useState('')
  const [ville, setVille] = useState('')
  const [contrat, setContrat] = useState('')

  const motCle = recherche.trim().toLowerCase()
  const offres = OFFRES.filter((o) =>
    (!motCle || o.titre.toLowerCase().includes(motCle) || o.competences.some((c) => c.toLowerCase().includes(motCle))) &&
    (!ville || o.localisation === ville) &&
    (!contrat || o.typeContrat === contrat),
  )

  return (
    <>
      <div className="entete-page">
        <div>
          <h1>Offres d'emploi</h1>
          <p className="muted">{offres.length} offre(s) disponible(s)</p>
        </div>
      </div>

      <div className="filtres">
        <input placeholder="Rechercher un poste ou une compétence (ex. Java, React…)" value={recherche} onChange={(e) => setRecherche(e.target.value)} />
        <select value={ville} onChange={(e) => setVille(e.target.value)}>
          <option value="">Toutes les villes</option>
          {VILLES.map((v) => <option key={v}>{v}</option>)}
        </select>
        <select value={contrat} onChange={(e) => setContrat(e.target.value)}>
          <option value="">Tous les contrats</option>
          {TYPES_CONTRAT.map((t) => <option key={t}>{t}</option>)}
        </select>
      </div>

      <div className="liste-offres">
        {offres.map((o) => <OffreCard key={o.id} offre={o} />)}
        {offres.length === 0 && <div className="carte vide">Aucune offre ne correspond à votre recherche.</div>}
      </div>
    </>
  )
}
