import { STATUTS } from '../data/mock.js'

// Badge coloré pour le statut d'une candidature
export default function StatusBadge({ statut }) {
  return <span className={`badge badge-${statut}`}>{STATUTS[statut] || statut}</span>
}
