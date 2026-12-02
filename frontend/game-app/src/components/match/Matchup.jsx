import { useLanguage } from '../../i18n/LanguageContext'
import './Matchup.scss'

/**
 * Two circles "TU" (you) against the opponent (Simulation, Challenge waiting, Challenge accepted).
 * middle:          '• • •' or 'VS'
 * withWaves:       on mobile shows the waves around the opponent (we are waiting)
 * opponentFaded:   the opponent is lighter (has not answered yet / is playing)
 *
 * @param {object} props - the component props
 * @param {string} props.opponentInitials
 * @param {string} [props.middle='• • •']
 * @param {boolean} [props.withWaves=true]
 * @param {boolean} [props.opponentFaded=true]
 * @returns {JSX.Element}
 */
export default function Matchup({ opponentInitials, middle = '• • •', withWaves = true, opponentFaded = true }) {
  const { t } = useLanguage()
  const vs = middle === 'VS'
  return (
    <div className="matchup">
      <Avatar text={t('matchup.you')} />
      <span
        aria-hidden={!vs}
        className={`matchup__title ${
          vs ? 'matchup__title--vs' : 'matchup__title--not-vs'
        }`}
      >
        {middle}
      </span>
      <div className="matchup__box">
        {withWaves && (
          <span aria-hidden="true" className="matchup__label">
            <img src="/icons/waves/wave-3.svg" alt="" className="matchup__icon" />
            <img src="/icons/waves/wave-2.svg" alt="" className="matchup__icon-2" />
            <img src="/icons/waves/wave-1.svg" alt="" className="matchup__icon-3" />
          </span>
        )}
        <Avatar text={opponentInitials} faded={opponentFaded} />
      </div>
    </div>
  )
}

/**
 * Circle with the initials of a player (faded = still waiting).
 *
 * @param {object} props - the component props
 * @param {string} props.text
 * @param {boolean} [props.faded=false]
 * @returns {JSX.Element}
 */
function Avatar({ text, faded = false }) {
  return (
    <div
      className={`matchup__avatar ${
        faded ? 'matchup__avatar--faded' : ''
      }`}
    >
      {text}
    </div>
  )
}
