import { useLanguage } from '../i18n/LanguageContext'
import { Link } from 'react-router'
import './MatchDeck.scss'

/**
 * A deck to choose before a match.
 * 3 states: Valid · Selected (thick border + "✓ Scelto") · Not valid (faded + 🔒)
 * - with onChoose → it is a button ("Scegli il mazzo" screen)
 * - with path → it is a link (deck list: it opens to edit it, even if not valid)
 *
 * @param {object} props - the component props
 * @param {object} props.deck
 * @param {boolean} [props.chosenOne=false]
 * @param {Function} [props.onChoose]
 * @param {string} [props.path]
 * @returns {JSX.Element}
 */
export default function MatchDeck({ deck, chosenOne = false, onChoose, path }) {
  const { t } = useLanguage()
  const { name, valid, reason, points, maxPoints } = deck
  // Under the name: the points if it is valid, otherwise the reason
  const info = valid ? t('api.deckPoints', { count: points, total: maxPoints }) : reason

  let styleName = 'match-deck__label--valid' // valid
  if (chosenOne) styleName = 'match-deck__label--chosen'
  if (!valid) styleName = 'match-deck__label--invalid'

  const content = (
    <>
      {/* Pile of 3 cards: 2 backs behind + the front in front */}
      <span className={`match-deck ${valid ? '' : 'match-deck--not-valid'}`} aria-hidden="true">
        <img src="/images/deck/back-2.png" alt="" className="match-deck__image" />
        <img src="/images/deck/back-1.png" alt="" className="match-deck__image-2" />
        <img src="/images/deck/front.png" alt="" className="match-deck__image-3" />
      </span>

      <span
        className={`match-deck__label ${styleName}`}
      >
        <span className="match-deck__label-2">{name}</span>
        {chosenOne ? (
          <span className="match-deck__label-3">{t('matchDeck.chosen')}</span>
        ) : valid ? (
          <span className="match-deck__label-4">{t('matchDeck.valid')}</span>
        ) : (
          <span className="match-deck__label-5">{t('matchDeck.notValid')}</span>
        )}
        <span className="match-deck__label-6">{info}</span>
      </span>
    </>
  )

  const classes = 'match-deck__layout'

  if (path) {
    return (
      <Link to={path} className={classes}>
        {content}
      </Link>
    )
  }

  return (
    <button
      type="button"
      onClick={onChoose}
      disabled={!valid}
      aria-pressed={chosenOne}
      className={`${classes} match-deck__button`}
    >
      {content}
    </button>
  )
}
