import { useState } from 'react'

export default function LoginPage() {
  const [email, setEmail] = useState('')
  const [motDePasse, setMotDePasse] = useState('')

  const envoyer = (e) => {
    e.preventDefault()
    // TODO sprint 3 : authApi.login(email, motDePasse) puis login(token, role, email)
  }

  return (
    <section className="carte">
      <h1>Connexion</h1>
      <form onSubmit={envoyer}>
        <label>Email
          <input type="email" value={email} onChange={(e) => setEmail(e.target.value)} required />
        </label>
        <label>Mot de passe
          <input type="password" value={motDePasse} onChange={(e) => setMotDePasse(e.target.value)} required />
        </label>
        <button type="submit">Se connecter</button>
      </form>
    </section>
  )
}
