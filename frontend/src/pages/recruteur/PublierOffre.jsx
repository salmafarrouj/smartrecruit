import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { TYPES_CONTRAT } from '../../data/mock.js'
import { offresApi } from '../../services/api.js'

const VIDE = { titre: '', description: '', localisation: '', typeContrat: 'CDI', experienceRequise: 0, dateLimite: '' }

export default function PublierOffre() {
  const { id } = useParams() // présent quand on modifie une offre existante (AB#17)
  const modification = Boolean(id)
  const [offre, setOffre] = useState(VIDE)
  const [competences, setCompetences] = useState([])
  const [nouvelle, setNouvelle] = useState('')
  const [erreur, setErreur] = useState('')
  const [publiee, setPubliee] = useState(false)
  const [envoi, setEnvoi] = useState(false)
  const [modeDemo, setModeDemo] = useState(false)

  // AB#17 : en modification, on pré-remplit le formulaire avec l'offre enregistrée
  useEffect(() => {
    if (!id) return
    offresApi.detail(id)
      .then((o) => {
        setOffre({
          titre: o.titre,
          description: o.description || '',
          localisation: o.localisation || '',
          typeContrat: o.typeContrat || 'CDI',
          experienceRequise: o.experienceRequise ?? 0,
          dateLimite: o.dateLimite || '',
        })
        setCompetences(o.competences || [])
      })
      .catch((err) => setErreur(`Impossible de charger l'offre : ${err.message}`))
  }, [id])

  const changer = (e) => setOffre({ ...offre, [e.target.name]: e.target.value })

  const ajouter = () => {
    const c = nouvelle.trim()
    if (c && !competences.includes(c)) setCompetences([...competences, c])
    setNouvelle('')
  }

  const publier = async (e) => {
    e.preventDefault()
    const aujourdhui = new Date().toISOString().slice(0, 10)
    if (competences.length === 0) {
      setErreur('Ajoutez au moins une compétence demandée.')
      return
    }
    if (offre.dateLimite <= aujourdhui) {
      setErreur("La date limite doit être après aujourd'hui.")
      return
    }
    setErreur('')
    setEnvoi(true)
    try {
      // AB#16 (publication) et AB#17 (modification) : enregistrement dans la base via l'API Spring Boot
      const donnees = { ...offre, experienceRequise: Number(offre.experienceRequise), competences }
      if (modification) {
        await offresApi.modifier(id, donnees)
      } else {
        await offresApi.publier(donnees)
      }
      setModeDemo(false)
      setPubliee(true)
    } catch (err) {
      if (err instanceof TypeError) {
        // Back-end injoignable (démonstration sans serveur) : on garde le comportement de la maquette
        setModeDemo(true)
        setPubliee(true)
      } else {
        setErreur(`La publication a échoué : ${err.message}`)
      }
    } finally {
      setEnvoi(false)
    }
  }

  if (publiee) {
    return (
      <div className="carte" style={{ maxWidth: 640, margin: '0 auto' }}>
        <h1>{modification ? 'Offre modifiée' : 'Offre publiée'}</h1>
        <div className="alerte alerte-succes">« {offre.titre} » {modification ? 'a bien été mise à jour.' : 'est maintenant visible par les candidats.'}</div>
        {modeDemo && <p className="muted">Mode démonstration : le serveur n'est pas joignable, l'offre n'a pas été enregistrée en base.</p>}
        <p style={{ display: 'flex', gap: 10 }}>
          <Link to="/recruteur" className="btn">Retour à mon espace</Link>
          {!modification && (
            <button className="btn-secondaire" onClick={() => { setOffre(VIDE); setCompetences([]); setPubliee(false) }}>Publier une autre offre</button>
          )}
        </p>
      </div>
    )
  }

  return (
    <div style={{ maxWidth: 760, margin: '0 auto' }}>
      <p><Link to="/recruteur" className="btn-lien">← Retour à mon espace</Link></p>
      <div className="carte">
        <h1>{modification ? "Modifier l'offre" : 'Publier une offre'}</h1>
        <p className="muted">Les compétences demandées servent au calcul du score de matching.</p>
        <form className="formulaire" onSubmit={publier}>
          <label>Titre du poste<input name="titre" value={offre.titre} onChange={changer} placeholder="Ex. Développeur Java / Spring Boot" required /></label>
          <label>Description<textarea name="description" value={offre.description} onChange={changer} required /></label>
          <div className="ligne">
            <label>Localisation<input name="localisation" value={offre.localisation} onChange={changer} placeholder="Ex. Casablanca" required /></label>
            <label>Type de contrat
              <select name="typeContrat" value={offre.typeContrat} onChange={changer}>
                {TYPES_CONTRAT.map((t) => <option key={t}>{t}</option>)}
              </select>
            </label>
          </div>
          <div className="ligne">
            <label>Expérience requise (années)<input type="number" min="0" name="experienceRequise" value={offre.experienceRequise} onChange={changer} /></label>
            <label>Date limite<input type="date" name="dateLimite" value={offre.dateLimite} onChange={changer} required /></label>
          </div>
          <label>Compétences demandées
            <div className="tags">
              {competences.map((c) => (
                <span key={c} className="tag">{c}<button type="button" onClick={() => setCompetences(competences.filter((x) => x !== c))} aria-label={`Retirer ${c}`}>×</button></span>
              ))}
              {competences.length === 0 && <span className="muted">Aucune compétence ajoutée</span>}
            </div>
          </label>
          <div style={{ display: 'flex', gap: 8 }}>
            <input placeholder="Ex. Java, React, SQL…" value={nouvelle} onChange={(e) => setNouvelle(e.target.value)}
              onKeyDown={(e) => { if (e.key === 'Enter') { e.preventDefault(); ajouter() } }} style={{ flex: 1 }} />
            <button type="button" className="btn-secondaire" onClick={ajouter}>Ajouter</button>
          </div>
          {erreur && <div className="alerte alerte-erreur">{erreur}</div>}
          <div><button type="submit" disabled={envoi}>{envoi ? 'Enregistrement…' : modification ? 'Enregistrer les modifications' : "Publier l'offre"}</button></div>
        </form>
      </div>
    </div>
  )
}
