import { LinkButton } from '../Button'
import './MatchResult.scss'

// How every outcome looks (from the Figma G5 / G5b)
const outcomes = {
  victory: {
    title: 'Hai vinto!',
    icon: '🏆',
    label: 'Vittoria',
    styleName: 'match-result__badge--victory',
  },
  // Not in the Figma: same structure, neutral grey colour (it can happen: same HP at the end of the match)
  draw: {
    title: 'Pareggio',
    icon: '🤝',
    label: 'Pareggio',
    styleName: 'match-result__badge--draw',
  },
  defeat: {
    title: 'Hai perso',
    icon: '✕',
    label: 'Sconfitta',
    styleName: 'match-result__badge--defeat',
  },
}

/**
 * G5 / G5b / DG4 / DG4b · Match result
 *
 * @param {object} props - the component props
 * @param {object} props.match
 * @returns {JSX.Element}
 */
export default function MatchResult({ match }) {
  const outcome = outcomes[match.outcome]

  const numbers = [
    { value: `${match.myHp} – ${match.opponentHp}`, label: 'PV finali' },
    { value: `+${match.creditsEarned}`, label: 'Crediti' },
    { value: match.round, label: 'Round' },
  ]

  return (
    <div className="match-result">
      <div className="match-result__column">
        <h1 className="match-result__title">{outcome.title}</h1>
        <p>
          contro {match.opponent.name} · {match.round} round
        </p>
      </div>

      <div className="match-result__column-2">
        {/* Circle with the outcome: icon + word (not only the colour) */}
        <div
          className={`match-result__column-3 ${outcome.styleName}`}
        >
          <span aria-hidden="true" className="match-result__title-2">
            {outcome.icon}
          </span>
          <span className="match-result__hidden-text visually-hidden">{outcome.label}</span>
        </div>

        {/* 3 boxes with the numbers */}
        <dl className="match-result__list">
          {numbers.map((n) => (
            <div
              key={n.label}
              className="match-result__row"
            >
              <dt className="match-result__term">{n.label}</dt>
              <dd className="match-result__value">{n.value}</dd>
            </div>
          ))}
        </dl>
      </div>

      <div className="match-result__column-4">
        <LinkButton to={`/match/${match.id}/details`} className="match-result__button">
          Vedi i dettagli
        </LinkButton>
        <LinkButton to="/" variant="secondary" className="match-result__button-2">
          Torna alla home
        </LinkButton>
      </div>
    </div>
  )
}
