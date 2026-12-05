import { Link } from 'react-router'
import { useLanguage } from '../../i18n/LanguageContext'
import CardImage from '../card/CardImage'
import './CollectionCard.scss'

/**
 * Collection card: image + badge with the copies (×2, ×3).
 * The badge only appears if you have more than one.
 *
 * @param {object} props - the component props
 * @param {object} props.card
 * @returns {JSX.Element}
 */
export default function CollectionCard({ card }) {
  const { t } = useLanguage()
  return (
    <Link to={`/collection/card/${card.id}`} className="collection-card">
      <CardImage card={card} className="collection-card__card-image" />
      {card.amount > 1 && (
        <span className="collection-card__label">
          ×{card.amount}
          <span className="visually-hidden">{t('collectionCard.copies')}</span>
        </span>
      )}
    </Link>
  )
}
