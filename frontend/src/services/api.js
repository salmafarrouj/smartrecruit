// Appels à l'API Spring Boot.
// L'adresse du back-end est définie dans le fichier .env (VITE_API_URL).

const API_URL = import.meta.env.VITE_API_URL || 'http://localhost:8080/api'

function getToken() {
  try {
    const s = JSON.parse(localStorage.getItem('smartrecruit_session'))
    return s?.token
  } catch {
    return null
  }
}

export async function apiFetch(chemin, options = {}) {
  const headers = { 'Content-Type': 'application/json', ...(options.headers || {}) }
  const token = getToken()
  if (token) headers.Authorization = `Bearer ${token}`

  const reponse = await fetch(`${API_URL}${chemin}`, { ...options, headers })
  if (!reponse.ok) {
    const message = await reponse.text()
    throw new Error(message || `Erreur ${reponse.status}`)
  }
  return reponse.status === 204 ? null : reponse.json()
}

// Exemples d'appels (à compléter au fil des sprints)
export const authApi = {
  login: (email, motDePasse) =>
    apiFetch('/auth/login', { method: 'POST', body: JSON.stringify({ email, motDePasse }) }),
}

export const offresApi = {
  lister: () => apiFetch('/offres'),
  detail: (id) => apiFetch(`/offres/${id}`),
  publier: (offre) => apiFetch('/offres', { method: 'POST', body: JSON.stringify(offre) }),
}
