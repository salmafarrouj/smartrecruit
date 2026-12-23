import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { useAuth } from '../../context/AuthContext.jsx'
import { profilApi } from '../../services/api.js'
import StatCard from '../../components/StatCard.jsx'
import StatusBadge from '../../components/StatusBadge.jsx'
import { CANDIDATURES_CANDIDAT, PROFIL_CANDIDAT, trouverOffre } from '../../data/mock.js'

const [PRENOM_DEMO, ...NOM_DEMO] = PROFIL_CANDIDAT.nom.split(' ')
const PROFIL_DEMO = { ...PROFIL_CANDIDAT, prenom: PRENOM_DEMO, nom: NOM_DEMO.join(' ') }

// Remplace les valeurs null renvoyées par l'API par des chaînes vides (champs de formulaire)
const versFormulaire = (p) => ({
  prenom: p.prenom || '',
  nom: p.nom || '',
  email: p.email || '',
  telephone: p.telephone || '',
  ville: p.ville || '',
  niveauEtude: p.niveauEtude || 'Bac+5',
  formation: p.formation || '',
  anneesExperience: p.anneesExperience ?? 0,
  competences: p.competences || [],
})

export default function DashboardCandidat() {
  const [onglet, setOnglet] = useState('candidatures')
  const { modeDemo, mettreAJour } = useAuth()
  // Les données de démonstration ne servent qu'en mode démo ; un vrai compte part d'un profil vide
  const [profil, setProfil] = useState(versFormulaire(modeDemo ? PROFIL_DEMO : {}))
  const [erreurProfil, setErreurProfil] = useState('')
  const [nouvelleCompetence, setNouvelleCompetence] = useState('')
  const [messageProfil, setMessageProfil] = useState('')
  const [cv, setCv] = useState(modeDemo ? PROFIL_CANDIDAT.cv : null)
  const [erreurCv, setErreurCv] = useState('')

  // Les candidatures seront lues dans la base au sprint 5 (AB#22) ; en attendant, seul le mode démo en affiche
  const candidatures = modeDemo ? CANDIDATURES_CANDIDAT : []
  const enCours = candidatures.filter((c) => !['ACCEPTEE', 'REFUSEE'].includes(c.statut)).length
  const entretiens = candidatures.filter((c) => c.statut === 'ENTRETIEN' || c.statut === 'PRESELECTIONNEE').length

  // AB#14 : chargement du vrai profil depuis l'API (GET /api/profil)
  useEffect(() => {
    if (modeDemo) return
    profilApi.lire()
      .then((p) => setProfil(versFormulaire(p)))
      .catch(() => setErreurProfil('Impossible de charger votre profil.'))
  }, [modeDemo])

  const changer = (e) => setProfil({ ...profil, [e.target.name]: e.target.value })

  const ajouterCompetence = () => {
    const c = nouvelleCompetence.trim()
    if (c && !profil.competences.includes(c)) setProfil({ ...profil, competences: [...profil.competences, c] })
    setNouvelleCompetence('')
  }

  const retirerCompetence = (c) => setProfil({ ...profil, competences: profil.competences.filter((x) => x !== c) })

  // AB#14 : enregistrement du profil (PUT /api/profil)
  const enregistrer = async (e) => {
    e.preventDefault()
    setMessageProfil('')
    setErreurProfil('')
    if (modeDemo) {
      setMessageProfil('Profil enregistré (mode démonstration : non sauvegardé sur le serveur).')
      return
    }
    try {
      const p = await profilApi.modifier({
        ...profil,
        anneesExperience: profil.anneesExperience === '' ? null : Number(profil.anneesExperience),
      })
      setProfil(versFormulaire(p))
      mettreAJour(p)
      setMessageProfil('Profil enregistré.')
    } catch (err) {
      setErreurProfil(`L'enregistrement a échoué : ${err.message}`)
    }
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
          <h1>Bonjour {profil.prenom}</h1>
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
              {candidatures.length === 0 && (
                <tr><td colSpan="4" className="vide">Vous n'avez pas encore postulé. <Link to="/offres" className="btn-lien">Voir les offres</Link></td></tr>
              )}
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
              <label>Prénom<input name="prenom" value={profil.prenom} onChange={changer} required /></label>
              <label>Nom<input name="nom" value={profil.nom} onChange={changer} required /></label>
            </div>
            <div className="ligne">
              <label>Téléphone<input name="telephone" value={profil.telephone} onChange={changer} /></label>
              <label>Ville<input name="ville" value={profil.ville} onChange={changer} /></label>
            </div>
            <div className="ligne">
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
            {erreurProfil && <div className="alerte alerte-erreur">{erreurProfil}</div>}
            <div><button type="submit">Enregistrer</button></div>
          </form>
        </div>
      )}

      {onglet === 'cv' && (
        <div className="carte">
          <h2>Mon CV</h2>
          {cv && <div className="alerte alerte-info" style={{ marginBottom: 16 }}>CV {modeDemo ? 'actuel' : 'sélectionné'} : <strong>{cv}</strong></div>}
          {!modeDemo && <p className="muted">L'enregistrement du CV sur le serveur arrive au sprint 5 (import du CV en PDF).</p>}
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
