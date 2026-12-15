import { useState } from 'react'
import { Link } from 'react-router-dom'
import StatCard from '../../components/StatCard.jsx'
import StatusBadge from '../../components/StatusBadge.jsx'
import { CANDIDATURES_CANDIDAT, PROFIL_CANDIDAT, trouverOffre } from '../../data/mock.js'

export default function DashboardCandidat() {
  const [onglet, setOnglet] = useState('candidatures')
  const [profil, setProfil] = useState(PROFIL_CANDIDAT)
  const [nouvelleCompetence, setNouvelleCompetence] = useState('')
  const [messageProfil, setMessageProfil] = useState('')
  const [cv, setCv] = useState(PROFIL_CANDIDAT.cv)
  const [erreurCv, setErreurCv] = useState('')

  const candidatures = CANDIDATURES_CANDIDAT
  const enCours = candidatures.filter((c) => !['ACCEPTEE', 'REFUSEE'].includes(c.statut)).length
  const entretiens = candidatures.filter((c) => c.statut === 'ENTRETIEN' || c.statut === 'PRESELECTIONNEE').length

  const changer = (e) => setProfil({ ...profil, [e.target.name]: e.target.value })

  const ajouterCompetence = () => {
    const c = nouvelleCompetence.trim()
    if (c && !profil.competences.includes(c)) setProfil({ ...profil, competences: [...profil.competences, c] })
    setNouvelleCompetence('')
  }

  const retirerCompetence = (c) => setProfil({ ...profil, competences: profil.competences.filter((x) => x !== c) })

  const enregistrer = (e) => {
    e.preventDefault()
    // Sera relié à PUT /api/candidats/me
    setMessageProfil('Profil enregistré.')
  }

  const choisirCv = (e) => {
    const fichier = e.target.files[0]
    if (!fichier) return
    if (fichier.type !== 'application/pdf') {
      setErreurCv('Seuls les fichiers PDF sont acceptés.')
      return
    }
    if (fichier.size > 5 * 1024 * 1024) {
      setErreurCv('Le fichier ne doit pas dépasser 5 Mo.')
      return
    }
    setErreurCv('')
    // Sera relié à POST /api/candidats/me/cv
    setCv(fichier.name)
  }

  return (
    <>
      <div className="entete-page">
        <div>
          <h1>Bonjour {profil.nom.split(' ')[0]}</h1>
          <p className="muted">Suivez vos candidatures et gérez votre profil.</p>
        </div>
        <Link to="/offres" className="btn">Voir les offres</Link>
      </div>

      <div className="grille-stats">
        <StatCard libelle="Candidatures envoyées" valeur={candidatures.length} />
        <StatCard libelle="En cours" valeur={enCours} />
        <StatCard libelle="Présélections / entretiens" valeur={entretiens} />
        <StatCard libelle="CV importé" valeur={cv ? 'Oui' : 'Non'} />
      </div>

      <div className="onglets">
        <button className={onglet === 'candidatures' ? 'actif' : ''} onClick={() => setOnglet('candidatures')}>Mes candidatures</button>
        <button className={onglet === 'profil' ? 'actif' : ''} onClick={() => setOnglet('profil')}>Mon profil</button>
        <button className={onglet === 'cv' ? 'actif' : ''} onClick={() => setOnglet('cv')}>Mon CV</button>
      </div>

      {onglet === 'candidatures' && (
        <div className="carte tableau-defilant">
          <table className="tableau">
            <thead>
              <tr><th>Offre</th><th>Entreprise</th><th>Date</th><th>Statut</th></tr>
            </thead>
            <tbody>
              {candidatures.map((c) => {
                const offre = trouverOffre(c.offreId)
                return (
                  <tr key={c.id}>
                    <td><Link to={`/offres/${offre.id}`} className="btn-lien">{offre.titre}</Link></td>
                    <td>{offre.entreprise}</td>
                    <td>{new Date(c.datePostulation).toLocaleDateString('fr-FR')}</td>
                    <td><StatusBadge statut={c.statut} /></td>
                  </tr>
                )
              })}
            </tbody>
          </table>
        </div>
      )}

      {onglet === 'profil' && (
        <div className="carte">
          <form className="formulaire" onSubmit={enregistrer}>
            <div className="ligne">
              <label>Nom complet<input name="nom" value={profil.nom} onChange={changer} /></label>
              <label>Téléphone<input name="telephone" value={profil.telephone} onChange={changer} /></label>
            </div>
            <div className="ligne">
              <label>Ville<input name="ville" value={profil.ville} onChange={changer} /></label>
              <label>Niveau d'études
                <select name="niveauEtude" value={profil.niveauEtude} onChange={changer}>
                  {['Bac', 'Bac+2', 'Bac+3', 'Bac+5', 'Doctorat'].map((n) => <option key={n}>{n}</option>)}
                </select>
              </label>
            </div>
            <div className="ligne">
              <label>Formation<input name="formation" value={profil.formation} onChange={changer} /></label>
              <label>Années d'expérience<input type="number" min="0" name="anneesExperience" value={profil.anneesExperience} onChange={changer} /></label>
            </div>
            <label>Compétences
              <div className="tags">
                {profil.competences.map((c) => (
                  <span key={c} className="tag">{c}<button type="button" onClick={() => retirerCompetence(c)} aria-label={`Retirer ${c}`}>×</button></span>
                ))}
              </div>
            </label>
            <div style={{ display: 'flex', gap: 8 }}>
              <input placeholder="Ajouter une compétence" value={nouvelleCompetence} onChange={(e) => setNouvelleCompetence(e.target.value)}
                onKeyDown={(e) => { if (e.key === 'Enter') { e.preventDefault(); ajouterCompetence() } }} style={{ flex: 1 }} />
              <button type="button" className="btn-secondaire" onClick={ajouterCompetence}>Ajouter</button>
            </div>
            {messageProfil && <div className="alerte alerte-succes">{messageProfil}</div>}
            <div><button type="submit">Enregistrer</button></div>
          </form>
        </div>
      )}

      {onglet === 'cv' && (
        <div className="carte">
          <h2>Mon CV</h2>
          {cv && <div className="alerte alerte-info" style={{ marginBottom: 16 }}>CV actuel : <strong>{cv}</strong></div>}
          <div className="zone-cv">
            <p>Importez votre CV au format <strong>PDF</strong> (5 Mo maximum).</p>
            <p className="muted">Le module IA en extraira vos compétences pour calculer votre score de matching.</p>
            <label className="btn" style={{ display: 'inline-flex' }}>
              Choisir un fichier
              <input type="file" accept="application/pdf" onChange={choisirCv} hidden />
            </label>
          </div>
          {erreurCv && <div className="alerte alerte-erreur" style={{ marginTop: 14 }}>{erreurCv}</div>}
        </div>
      )}
    </>
  )
}
