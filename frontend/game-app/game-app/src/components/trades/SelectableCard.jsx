import { useLanguage } from '../../i18n/LanguageContext'
import { rarityColor } from '../../data/rarity'
import './SelectableCard.scss'

const reasons = { deck: 'selectableCard.inDeck', reserved: 'selectableCard.reserved' }

/**
 * Card to choose in the "Nuova proposta" (new proposal). Locked = dark veil + reason, it cannot be tapped.
 *
 * @param {object} props - the component props
 * @param {object} props.card
 * @param {boolean} props.choice - true if it is the chosen card
 * @param {Function} props.onChoose
 * @returns {JSX.Element}
 */
export default function SelectableCard({ card, choice, onChoose }) {
  const { t, label } = useLanguage()
  const locked = Boolean(card.locked)
  return (
    <button
      type="button"
      onClick={onChoose}
      disabled={locked}
      aria-pressed={choice}
      className="selectable-card"
    >
      <span className={`selectable-card__label ${choice ? 'selectable-card__label--choice' : ''}`}>
        {/* Cropped thumbnail: shows only the illustration (or the old complete image) */}
        <img src={card.illustration ?? card.image} alt="" className="selectable-card__image" />
        {choice && (
          <span className="selectable-card__label-2">{t('selectableCard.chosen')}</span>
        )}
        {locked && (
          <>
            <span className="selectable-card__label-3" />
            <span className="selectable-card__label-4">{t(reasons[card.locked])}</span>
          </>
        )}
      </span>
      <span>{card.name}</span>
      <span className={rarityColor[card.rarity]}>
        <span aria-hidden="true">◆ </span>
        {label(card.rarity)}
      </span>
    </button>
  )
}
