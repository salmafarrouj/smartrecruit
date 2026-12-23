import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext.jsx'
import { authApi } from '../services/api.js'

const ESPACE = { CANDIDAT: '/candidat', RECRUTEUR: '/recruteur' }

export default function RegisterPage() {
  const [role, setRole] = useState('CANDIDAT')
  const [form, setForm] = useState({ prenom: '', nom: '', email: '', motDePasse: '', confirmation: '', entreprise: '' })
  const [erreur, setErreur] = useState('')
  const [envoi, setEnvoi] = useState(false)
  const { connecter } = useAuth()
  const navigate = useNavigate()

  const changer = (e) => setForm({ ...form, [e.target.name]: e.target.value })

  const envoyer = async (e) => {
    e.preventDefault()
    if (form.motDePasse.length < 8) {
      setErreur('Le mot de passe doit contenir au moins 8 caractères.')
      return
    }
    if (form.motDePasse !== form.confirmation) {
      setErreur('Les deux mots de passe ne correspondent pas.')
      return
    }
    setErreur('')
    setEnvoi(true)
    try {
      // AB#10 (candidat) et AB#11 (recruteur et son entreprise) : création du compte par l'API
      const reponse = await authApi.register({
        role,
        prenom: form.prenom,
        nom: form.nom,
        email: form.email,
        motDePasse: form.motDePasse,
        entreprise: role === 'RECRUTEUR' ? form.entreprise : null,
      })
      connecter(reponse) // le compte est créé et l'utilisateur est connecté directement
      navigate(ESPACE[reponse.utilisateur.role])
    } catch (err) {
      setErreur(err instanceof TypeError
        ? "Serveur injoignable : l'inscription n'est pas possible pour le moment."
        : err.message)
    } finally {
      setEnvoi(false)
    }
  }

  return (
    <div className="auth">
      <div className="carte">
        <h1>Créer un compte</h1>
        <p className="muted">Choisissez votre profil.</p>
        <form className="formulaire" onSubmit={envoyer}>
          <div className="choix-role">
            <button type="button" className={role === 'CANDIDAT' ? 'selectionne' : ''} onClick={() => setRole('CANDIDAT')}>
              Je cherche un emploi
              <small className="muted">Candidat</small>
            </button>
            <button type="button" className={role === 'RECRUTEUR' ? 'selectionne' : ''} onClick={() => setRole('RECRUTEUR')}>
              Je recrute
              <small className="muted">Recruteur</small>
            </button>
          </div>
          <div className="ligne">
            <label>Prénom<input name="prenom" value={form.prenom} onChange={changer} required /></label>
            <label>Nom<input name="nom" value={form.nom} onChange={changer} required /></label>
          </div>
          {role === 'RECRUTEUR' && (
            <label>Entreprise<input name="entreprise" value={form.entreprise} onChange={changer} required /></label>
          )}
          <label>Email<input type="email" name="email" value={form.email} onChange={changer} required /></label>
          <label>Mot de passe<input type="password" name="motDePasse" value={form.motDePasse} onChange={changer} required /></label>
          <label>Confirmer le mot de passe<input type="password" name="confirmation" value={form.confirmation} onChange={changer} required /></label>
          {erreur && <div className="alerte alerte-erreur">{erreur}</div>}
          <button type="submit" disabled={envoi}>{envoi ? 'Création…' : 'Créer mon compte'}</button>
        </form>
        <p className="muted">Déjà inscrit ? <Link to="/login" className="btn-lien">Se connecter</Link></p>
      </div>
    </div>
  )
}
