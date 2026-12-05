import { useLanguage } from '../../i18n/LanguageContext'
import { LinkButton } from '../Button'
import './MatchResult.scss'

// How every outcome looks
const outcomes = {
  victory: {
    title: 'matchResult.youWon',
    icon: '🏆',
    label: 'outcome.victory',
    styleName: 'match-result__badge--victory',
  },
  // Draw: same structure, neutral grey colour (it can happen: same HP at the end of the match)
  draw: {
    title: 'outcome.draw',
    icon: '🤝',
    label: 'outcome.draw',
    styleName: 'match-result__badge--draw',
  },
  defeat: {
    title: 'matchResult.youLost',
    icon: '✕',
    label: 'outcome.defeat',
    styleName: 'match-result__badge--defeat',
  },
}

/**
 * Match result
 *
 * @param {object} props - the component props
 * @param {object} props.match
 * @returns {JSX.Element}
 */
export default function MatchResult({ match }) {
  const { t } = useLanguage()
  const outcome = outcomes[match.outcome]

  const numbers = [
    { value: `${match.myHp} – ${match.opponentHp}`, label: t('matchResult.finalHp') },
    { value: `+${match.creditsEarned}`, label: t('matchResult.credits') },
    { value: match.round, label: t('matchResult.round') },
  ]

  return (
    <div className="match-result">
      <div className="match-result__column">
        <h1 className="match-result__title">{t(outcome.title)}</h1>
        <p>{t('matchResult.againstRounds', { name: match.opponent.name, round: match.round })}</p>
      </div>

      <div className="match-result__column-2">
        {/* Circle with the outcome: icon + word (not only the colour) */}
        <div
          className={`match-result__column-3 ${outcome.styleName}`}
        >
          <span aria-hidden="true" className="match-result__title-2">
            {outcome.icon}
          </span>
          <span className="match-result__hidden-text visually-hidden">{t(outcome.label)}</span>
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
        <LinkButton to={`/match/${match.id}/details`} className="match-result__button">{t('matchResult.seeTheDetails')}</LinkButton>
        <LinkButton to="/" variant="secondary" className="match-result__button-2">{t('matchResult.backToHome')}</LinkButton>
      </div>
    </div>
  )
}
