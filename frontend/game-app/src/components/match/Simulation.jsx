import Matchup from './Matchup'
import { useLanguage } from '../../i18n/LanguageContext'
import { initials } from '../../utils/text'
import './Simulation.scss'

/**
 * "Stiamo simulando la partita" (simulating the match): YOU against the opponent.
 *
 * @param {object} props - the component props
 * @param {object} props.match
 * @returns {JSX.Element}
 */
export default function Simulation({ match }) {
  const { t } = useLanguage()
  return (
    <div className="simulation" aria-live="polite">
      <div className="simulation__column">
        <h1 className="simulation__title">{t('simulation.weAreSimulatingThe')}</h1>
        <p>
          {t('simulation.againstSDeckIt', { myDeck: match.myDeck, name: match.opponent.name })}{' '}<span className="simulation__label">{t('simulation.theResultArrivesEven')}</span>
        </p>
      </div>

      <div className="simulation__box">
        <Matchup opponentInitials={initials(match.opponent.name)} />
      </div>
    </div>
  )
}
