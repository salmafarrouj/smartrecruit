// Carte de statistique pour les tableaux de bord
export default function StatCard({ libelle, valeur }) {
  return (
    <div className="stat">
      <span>{libelle}</span>
      <strong>{valeur}</strong>
    </div>
  )
}
