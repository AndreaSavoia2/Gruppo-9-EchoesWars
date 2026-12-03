import { useLanguage } from '../../i18n/LanguageContext'
import './Matchup.scss'

/**
 * Two circles "TU" (you) against the opponent (Simulation, Challenge waiting, Challenge accepted).
 * middle:          '• • •' or 'VS'
 * withWaves:       animated waves around the opponent (we are waiting)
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
          // Three rings that grow from the circle and fade away, one after the other
          <span aria-hidden="true" className="matchup__waves">
            <span className="matchup__wave" />
            <span className="matchup__wave matchup__wave--second" />
            <span className="matchup__wave matchup__wave--third" />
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
