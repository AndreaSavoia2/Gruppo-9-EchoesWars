import { rarityColor } from '../../data/rarity'
import CardImage from '../card/CardImage'
import { useLanguage } from '../../i18n/LanguageContext'
import './TradeCard.scss'

/**
 * A card inside a proposal: label above ("Ti offre"), image, name and rarity below.
 * compact = true → name and rarity on the same row ("Custode · ◆ Rara")
 *
 * @param {object} props - the component props
 * @param {string} props.label
 * @param {object} props.card
 * @param {boolean} [props.showName=true]
 * @param {boolean} [props.compact=false]
 * @param {string} [props.align='center']
 * @returns {JSX.Element}
 */
export default function TradeCard({ label, card, showName = true, compact = false, align = 'center' }) {
  const { label: translateValue } = useLanguage()
  const alignment = { center: 'trade-card--center', start: 'trade-card--start', end: 'trade-card--end' }[align]
  const rarity = (
    <span className={rarityColor[card.rarity]}>
      <span aria-hidden="true">◆ </span>
      {translateValue(card.rarity)}
    </span>
  )
  return (
    <div className={`trade-card__column ${alignment}`}>
      {label && <span className="trade-card__label">{label}</span>}
      <CardImage card={card} className="trade-card__card-image" />
      {compact ? (
        <span>
          {card.name} · {rarity}
        </span>
      ) : (
        <>
          {showName && <span className="trade-card__label-2">{card.name}</span>}
          {rarity}
        </>
      )}
    </div>
  )
}
