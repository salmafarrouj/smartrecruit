// Barre du score de matching (0 à 100 %)
export default function ScoreBar({ score }) {
  const couleur = score >= 75 ? 'var(--vert)' : score >= 50 ? 'var(--orange)' : 'var(--rouge)'
  return (
    <div className="score" title={`Score de matching : ${score} %`}>
      <div className="score-barre">
        <div style={{ width: `${score}%`, background: couleur }} />
      </div>
      <strong style={{ color: couleur }}>{score} %</strong>
    </div>
  )
}
