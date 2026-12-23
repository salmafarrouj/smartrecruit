import { useEffect, useState } from 'react'
import OffreCard from '../components/OffreCard.jsx'
import { OFFRES, TYPES_CONTRAT } from '../data/mock.js'
import { offresApi } from '../services/api.js'

// Filtre appliqué localement en mode démonstration (serveur injoignable)
function filtrerDemo(liste, motCle, ville, contrat) {
  const mot = motCle.trim().toLowerCase()
  return liste.filter((o) =>
    (!mot || o.titre.toLowerCase().includes(mot) || o.competences.some((c) => c.toLowerCase().includes(mot))) &&
    (!ville || o.localisation === ville) &&
    (!contrat || o.typeContrat === contrat),
  )
}

export default function OffresPage() {
  const [recherche, setRecherche] = useState('')
  const [ville, setVille] = useState('')
  const [contrat, setContrat] = useState('')
  const [offres, setOffres] = useState([])
  const [villes, setVilles] = useState([])
  const [modeDemo, setModeDemo] = useState(false)
  const [chargement, setChargement] = useState(true)
  const [erreur, setErreur] = useState('')

  // Liste des villes proposées dans le filtre (à partir de toutes les offres)
  useEffect(() => {
    offresApi.lister()
      .then((toutes) => setVilles([...new Set(toutes.map((o) => o.localisation))].sort()))
      .catch(() => setVilles([...new Set(OFFRES.map((o) => o.localisation))]))
  }, [])

  // AB#18 : recherche côté serveur (GET /api/offres?q=…&ville=…&typeContrat=…), relancée 300 ms après la frappe
  useEffect(() => {
    const minuteur = setTimeout(() => {
      offresApi.lister({ q: recherche.trim(), ville, typeContrat: contrat })
        .then((liste) => { setOffres(liste); setModeDemo(false); setErreur('') })
        .catch((err) => {
          if (err instanceof TypeError) {
            setModeDemo(true)
            setOffres(filtrerDemo(OFFRES, recherche, ville, contrat))
          } else {
            setErreur(`Impossible de charger les offres : ${err.message}`)
          }
        })
        .finally(() => setChargement(false))
    }, 300)
    return () => clearTimeout(minuteur)
  }, [recherche, ville, contrat])

  return (
    <>
      <div className="entete-page">
        <div>
          <h1>Offres d'emploi</h1>
          <p className="muted">{chargement ? 'Chargement…' : `${offres.length} offre(s) disponible(s)`}</p>
        </div>
      </div>

      <div className="filtres">
        <input placeholder="Rechercher un poste, une compétence ou une entreprise (ex. Java, React…)" value={recherche} onChange={(e) => setRecherche(e.target.value)} />
        <select value={ville} onChange={(e) => setVille(e.target.value)}>
          <option value="">Toutes les villes</option>
          {villes.map((v) => <option key={v}>{v}</option>)}
        </select>
        <select value={contrat} onChange={(e) => setContrat(e.target.value)}>
          <option value="">Tous les contrats</option>
          {TYPES_CONTRAT.map((t) => <option key={t}>{t}</option>)}
        </select>
      </div>

      {modeDemo && <div className="alerte alerte-info" style={{ marginBottom: 16 }}>Mode démonstration : serveur injoignable, offres d'exemple.</div>}
      {erreur && <div className="alerte alerte-erreur" style={{ marginBottom: 16 }}>{erreur}</div>}

      <div className="liste-offres">
        {offres.map((o) => <OffreCard key={o.id} offre={o} />)}
        {!chargement && offres.length === 0 && <div className="carte vide">Aucune offre ne correspond à votre recherche.</div>}
      </div>
    </>
  )
}
