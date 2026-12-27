import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { useAuth } from '../../context/AuthContext.jsx'
import { candidatApi, profilApi } from '../../services/api.js'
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
  // Mode démo : nom du fichier ; vrai compte : { nomFichier, dateImport, competencesDetectees, sourceAnalyse }
  const [cv, setCv] = useState(modeDemo ? { nomFichier: PROFIL_CANDIDAT.cv, competencesDetectees: [] } : null)
  const [erreurCv, setErreurCv] = useState('')
  const [envoiCv, setEnvoiCv] = useState(false)
  const [messageCv, setMessageCv] = useState('')

  // AB#26 : mes candidatures et leur statut (GET /api/candidat/candidatures)
  const [mesCandidatures, setMesCandidatures] = useState([])
  const candidatures = modeDemo
    ? CANDIDATURES_CANDIDAT.map((c) => {
      const offre = trouverOffre(c.offreId)
      return { ...c, offreTitre: offre.titre, entreprise: offre.entreprise }
    })
    : mesCandidatures
  const enCours = candidatures.filter((c) => !['ACCEPTEE', 'REFUSEE'].includes(c.statut)).length
  const entretiens = candidatures.filter((c) => c.statut === 'ENTRETIEN' || c.statut === 'PRESELECTIONNEE').length

  // AB#14 : chargement du vrai profil depuis l'API (GET /api/profil), puis du CV et des candidatures
  useEffect(() => {
    if (modeDemo) return
    profilApi.lire()
      .then((p) => setProfil(versFormulaire(p)))
      .catch(() => setErreurProfil('Impossible de charger votre profil.'))
    candidatApi.monCv().then(setCv).catch(() => setCv(null)) // 404 : aucun CV importé
    candidatApi.mesCandidatures().then(setMesCandidatures).catch(() => setMesCandidatures([]))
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

  // AB#21 : import du CV PDF (5 Mo maximum) ; AB#31 : le module IA en extrait les compétences
  const choisirCv = async (e) => {
    const fichier = e.target.files[0]
    e.target.value = '' // permet de choisir à nouveau le même fichier
    if (!fichier) return
    setErreurCv('')
    setMessageCv('')
    if (fichier.type !== 'application/pdf' && !fichier.name.toLowerCase().endsWith('.pdf')) {
      setErreurCv('Seuls les fichiers PDF sont acceptés.')
      return
    }
    if (fichier.size > 5 * 1024 * 1024) {
      setErreurCv('Le fichier ne doit pas dépasser 5 Mo.')
      return
    }
    if (modeDemo) {
      setCv({ nomFichier: fichier.name, competencesDetectees: [] })
      setMessageCv('CV sélectionné (mode démonstration : non envoyé au serveur).')
      return
    }
    setEnvoiCv(true)
    try {
      const resultat = await candidatApi.importerCv(fichier)
      setCv(resultat)
      setMessageCv(`CV importé et analysé : ${resultat.competencesDetectees.length} compétence(s) détectée(s).`
        + (candidatures.length ? ' Le score de matching de vos candidatures a été mis à jour.' : ''))
    } catch (err) {
      setErreurCv(`L'import a échoué : ${err.message}`)
    } finally {
      setEnvoiCv(false)
    }
  }

  const voirMonCv = () => candidatApi.ouvrirMonCv().catch((err) => setErreurCv(err.message))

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
              {candidatures.map((c) => (
                <tr key={c.id}>
                  <td><Link to={`/offres/${c.offreId}`} className="btn-lien">{c.offreTitre}</Link></td>
                  <td>{c.entreprise || '—'}</td>
                  <td>{new Date(c.datePostulation).toLocaleDateString('fr-FR')}</td>
                  <td><StatusBadge statut={c.statut} /></td>
                </tr>
              ))}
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
          {cv && (
            <div className="alerte alerte-info" style={{ marginBottom: 16 }}>
              CV actuel : <strong>{cv.nomFichier}</strong>
              {cv.dateImport && <> – importé le {new Date(cv.dateImport).toLocaleDateString('fr-FR')}</>}
              {!modeDemo && <> – <button type="button" className="btn-lien" onClick={voirMonCv}>Voir le PDF</button></>}
            </div>
          )}
          {cv && cv.competencesDetectees?.length > 0 && (
            <div style={{ marginBottom: 16 }}>
              <p><strong>Compétences détectées par l'IA</strong> <span className="muted">({cv.sourceAnalyse})</span></p>
              <div className="tags">{cv.competencesDetectees.map((c) => <span key={c} className="tag tag-vert">{c}</span>)}</div>
              <p className="muted">Elles s'ajoutent aux compétences de votre profil pour calculer votre score de matching.</p>
            </div>
          )}
          <div className="zone-cv">
            <p>Importez votre CV au format <strong>PDF</strong> (5 Mo maximum).</p>
            <p className="muted">Le module IA en extrait vos compétences pour calculer votre score de matching.</p>
            <label className="btn" style={{ display: 'inline-flex', opacity: envoiCv ? 0.6 : 1 }}>
              {envoiCv ? 'Analyse en cours…' : cv ? 'Remplacer mon CV' : 'Choisir un fichier'}
              <input type="file" accept="application/pdf" onChange={choisirCv} disabled={envoiCv} hidden />
            </label>
          </div>
          {messageCv && <div className="alerte alerte-succes" style={{ marginTop: 14 }}>{messageCv}</div>}
          {erreurCv && <div className="alerte alerte-erreur" style={{ marginTop: 14 }}>{erreurCv}</div>}
        </div>
      )}
    </>
  )
}
