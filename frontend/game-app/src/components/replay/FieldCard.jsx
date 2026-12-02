import CardImage from '../card/CardImage'
import { useLanguage } from '../../i18n/LanguageContext'
import { useCountDown } from '../../hooks/useCountDown'
import './FieldCard.scss'

/**
 * Dashed space where the played card sits, with the DEF at the bottom right.
 * Animations ("battle-" classes in battle.css):
 *   entering    → the card flies from the deck and flips (just drawn)
 *   previousDef → the DEF counts down from this number to the current one
 *   destroyed   → the card just destroyed: it goes dark and flies to the discards
 * card = null and destroyed = null → empty space
 *
 * @param {object} props - the component props
 * @param {object|null} props.card - the card on the field (with the current DEF)
 * @param {boolean} [props.entering=false] - true if it has just been drawn
 * @param {number} [props.previousDef] - the DEF before, to make it drop
 * @param {object|null} [props.destroyed=null] - the card just destroyed
 * @param {number} [props.speed=1] - 1 normal, 2 double
 * @returns {JSX.Element}
 */
export default function FieldCard({ card, entering = false, previousDef, destroyed = null, speed = 1 }) {
  const { t } = useLanguage()
  const shown = card ?? destroyed
  const finalDef = card ? card.def : 0
  const { value: def, counting } = useCountDown(previousDef ?? finalDef, finalDef, speed)
  const animation = card && entering ? 'battle-draw' : !card && destroyed ? 'battle-destroyed' : ''

  return (
    <div className="field-card">
      {shown && (
        <div className={`field-card__box ${animation}`}>
          {animation === 'battle-draw' ? (
            // Two faces: the back is visible until the card flips
            <span className="battle-faces">
              <span className="battle-face">
                <CardImage card={shown} className="field-card__card-image" />
              </span>
              <span className="battle-face battle-face-back" aria-hidden="true">
                <img src="/icons/star.png" alt="" />
              </span>
            </span>
          ) : (
            <CardImage card={shown} className="field-card__card-image-2" />
          )}
          <span
            className={`field-card__label-4 ${
              counting ? 'battle-def-hit' : ''
            }`}
          >{t('fieldCard.def', { def })}
          </span>
        </div>
      )}
    </div>
  )
}
