import FieldCard from './FieldCard'
import { useLanguage } from '../../i18n/LanguageContext'
import CardImage from '../card/CardImage'
import './PlayerSide.scss'

/**
 * One side of the battlefield:
 * pill with name + HP, and below: deck · card on the field · discards.
 * atTop = true for the opponent (the pill goes above the field)
 *
 * @param {object} props - the component props
 * @param {string} props.name
 * @param {object} props.status - snapshot of this side (hp, deckCount, discardCount, card...)
 * @param {boolean} [props.atTop] - true for the opponent
 * @param {boolean} [props.hideCard] - hides the card on the field (e.g. during the clash animation)
 * @param {boolean} [props.entering] - the card on the field has just been drawn (flies from the deck)
 * @param {number} [props.previousDef] - DEF of the card at the start of the round (to make it drop)
 * @param {object|null} [props.destroyed] - card just destroyed (flies to the discards)
 * @param {number} [props.previousHp] - HP at the start of the round (if they drop, the heart pulses)
 * @param {number} [props.speed] - 1 normal, 2 double
 * @returns {JSX.Element}
 */
export default function PlayerSide({ name, status, atTop, hideCard, entering, previousDef, destroyed, previousHp, speed }) {
  const { t } = useLanguage()
  // HP lost: the heart pulses (key = hp: the animation restarts at every new value)
  const hpHit = previousHp !== undefined && status.hp < previousHp
  const pill = (
    <p className="player-side">
      {name}
      <span
        key={status.hp}
        className={`player-side__label ${hpHit ? 'battle-hp-hit' : ''} ${
          status.hp <= 3 ? 'battle-hp-low' : ''
        }`}
      >
        <span aria-hidden="true" className="player-side__label-2">♥</span>
        {t('playerSide.hp', { hp: status.hp })}</span>
    </p>
  )

  return (
    <section aria-label={name} className="player-side__section">
      {atTop && pill}

      <div className="player-side__row battle-field">
        <Pile label={t('playerSide.deck')} count={status.deckCount}>
          {[6, 3, 0].map((offset) => (
            <span
              key={offset}
              style={{ top: offset, left: offset }}
              className="player-side__label-3"
            >
              <img src="/icons/star.png" alt="" className="player-side__icon" />
            </span>
          ))}
        </Pile>

        <FieldCard
          card={hideCard ? null : status.card}
          entering={entering}
          previousDef={previousDef}
          destroyed={hideCard ? null : destroyed}
          speed={speed}
        />

        <Pile label={t('playerSide.discards')} count={status.discardCount}>
          {status.lastDiscarded && (
            <>
              {[
                [6, 'player-side__discard--faded'],
                [3, 'player-side__discard--faded'],
                [0, 'player-side__discard--top'],
              ].map(([offset, opacity]) => (
                <div key={offset} style={{ top: offset, left: offset }} className={`player-side__box ${opacity}`}>
                  <CardImage card={status.lastDiscarded} className="player-side__card-image" />
                </div>
              ))}
              <span className="player-side__label-4" />
            </>
          )}
        </Pile>
      </div>

      {!atTop && pill}
    </section>
  )
}

/**
 * Pile of cards with the number in a badge at the top right
 *
 * @param {object} props - the component props
 * @param {string} props.label
 * @param {number} props.count
 * @param {React.ReactNode} props.children
 * @returns {JSX.Element}
 */
function Pile({ label, count, children }) {
  return (
    <div className="player-side__pile">
      {children}
      <span className="player-side__pile-label">
        <span className="visually-hidden">{label}: </span>
        {count}
      </span>
    </div>
  )
}
