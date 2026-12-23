// Appels à l'API Spring Boot.
// L'adresse du back-end est définie dans le fichier .env (VITE_API_URL).

const API_URL = import.meta.env.VITE_API_URL || 'http://localhost:8080/api'
const CLE = 'smartrecruit_session'

function getToken() {
  try {
    return JSON.parse(localStorage.getItem(CLE))?.token
  } catch {
    return null
  }
}

export async function apiFetch(chemin, options = {}) {
  // Un envoi de fichier (FormData) fixe lui-même son Content-Type (multipart)
  const estFormulaire = options.body instanceof FormData
  const headers = { ...(estFormulaire ? {} : { 'Content-Type': 'application/json' }), ...(options.headers || {}) }
  const token = getToken()
  if (token && token !== 'token-demo') headers.Authorization = `Bearer ${token}`

  const reponse = await fetch(`${API_URL}${chemin}`, { ...options, headers })

  // Jeton expiré ou invalide : on déconnecte l'utilisateur
  if (reponse.status === 401 && headers.Authorization) {
    localStorage.removeItem(CLE)
    window.location.assign('/login')
  }

  if (!reponse.ok) {
    const texte = await reponse.text()
    let message = texte
    try {
      message = JSON.parse(texte).message || texte
    } catch {
      // réponse non JSON : on garde le texte brut
    }
    const erreur = new Error(message || `Erreur ${reponse.status}`)
    erreur.status = reponse.status
    throw erreur
  }
  if (options.brut) return reponse
  return reponse.status === 204 ? null : reponse.json()
}

// Ouvre un PDF protégé (le jeton est envoyé dans l'en-tête, donc pas de simple lien)
export async function ouvrirPdf(chemin) {
  const fenetre = window.open('', '_blank')
  try {
    const reponse = await apiFetch(chemin, { brut: true })
    const url = URL.createObjectURL(await reponse.blob())
    if (fenetre) fenetre.location.href = url
    else window.location.assign(url)
  } catch (err) {
    if (fenetre) fenetre.close()
    throw err
  }
}

export const authApi = {
  login: (email, motDePasse) =>
    apiFetch('/auth/login', { method: 'POST', body: JSON.stringify({ email, motDePasse }) }),
  register: (donnees) =>
    apiFetch('/auth/register', { method: 'POST', body: JSON.stringify(donnees) }),
}

export const profilApi = {
  lire: () => apiFetch('/profil'),
  modifier: (profil) => apiFetch('/profil', { method: 'PUT', body: JSON.stringify(profil) }),
}

export const offresApi = {
  // AB#18 : filtres facultatifs { q, ville, typeContrat }
  lister: (filtres = {}) => {
    const params = new URLSearchParams(Object.entries(filtres).filter(([, v]) => v))
    const qs = params.toString()
    return apiFetch(`/offres${qs ? `?${qs}` : ''}`)
  },
  detail: (id) => apiFetch(`/offres/${id}`),
  publier: (offre) => apiFetch('/offres', { method: 'POST', body: JSON.stringify(offre) }),
  // AB#17 : gestion de ses offres par le recruteur
  mesOffres: () => apiFetch('/recruteur/offres'),
  modifier: (id, offre) => apiFetch(`/offres/${id}`, { method: 'PUT', body: JSON.stringify(offre) }),
  supprimer: (id) => apiFetch(`/offres/${id}`, { method: 'DELETE' }),
}

// Sprint 5 : CV et candidatures du candidat
export const candidatApi = {
  monCv: () => apiFetch('/candidat/cv'),
  importerCv: (fichier) => {
    const donnees = new FormData()
    donnees.append('fichier', fichier)
    return apiFetch('/candidat/cv', { method: 'POST', body: donnees })
  },
  ouvrirMonCv: () => ouvrirPdf('/candidat/cv/fichier'),
  mesCandidatures: () => apiFetch('/candidat/candidatures'),
  postuler: (offreId, lettreMotivation) =>
    apiFetch(`/offres/${offreId}/candidatures`, { method: 'POST', body: JSON.stringify({ lettreMotivation }) }),
}

// Sprints 5 et 6 : candidatures reçues et statistiques du recruteur
export const recruteurApi = {
  candidatures: (offreId) => apiFetch(`/recruteur/offres/${offreId}/candidatures`),
  changerStatut: (candidatureId, statut) =>
    apiFetch(`/recruteur/candidatures/${candidatureId}/statut`, { method: 'PATCH', body: JSON.stringify({ statut }) }),
  ouvrirCv: (candidatureId) => ouvrirPdf(`/recruteur/candidatures/${candidatureId}/cv`),
  statistiques: () => apiFetch('/recruteur/statistiques'),
}

// Sprint 6 : administration
export const adminApi = {
  utilisateurs: () => apiFetch('/admin/utilisateurs'),
  changerActif: (id, actif) =>
    apiFetch(`/admin/utilisateurs/${id}/actif`, { method: 'PATCH', body: JSON.stringify({ actif }) }),
  statistiques: () => apiFetch('/admin/statistiques'),
}
