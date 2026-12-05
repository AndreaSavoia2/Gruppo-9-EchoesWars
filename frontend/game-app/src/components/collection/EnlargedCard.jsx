import { useEffect, useRef } from 'react'
import { useLanguage } from '../../i18n/LanguageContext'
import CardImage from '../card/CardImage'
import './EnlargedCard.scss'

/**
 * Enlarged card: dark veil + "Chiudi" (close) button + big card + name.
 * It closes with: Close button · tap on the veil · Esc key.
 *
 * @param {object} props - the component props
 * @param {object} props.card
 * @param {Function} props.onClose
 * @returns {JSX.Element}
 */
export default function EnlargedCard({ card, onClose }) {
  const { t } = useLanguage()
  const close = useRef(null)

  // [] = only once, when the card opens: moves the keyboard focus onto the "Chiudi" button
  useEffect(() => {
    close.current?.focus()
  }, [])

  // The Esc key closes the card. "return" removes the listener when the card closes.
  useEffect(() => {
    const onKey = (event) => event.key === 'Escape' && onClose()
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [onClose])

  return (
    <div className="enlarged-card">
      {/* Dark veil: tapping it closes the window */}
      <button
        type="button"
        aria-label={t('enlargedCard.close')}
        tabIndex={-1}
        onClick={onClose}
        className="enlarged-card__button"
      />

      <div role="dialog" aria-modal="true" aria-label={t('enlargedCard.enlargedCard', { name: card.name })} className="enlarged-card__column">
        <button
          ref={close}
          type="button"
          onClick={onClose}
          className="enlarged-card__button-2"
        >{t('enlargedCard.close2')}</button>

        {/* The card always keeps the 560×785 proportions.
            Mobile: at most 362px wide (or the screen minus the margins).
            Desktop: at most 785px high, but smaller if the screen is short. */}
        <CardImage
          card={card}
          className="enlarged-card__card-image"
        />

        <p className="enlarged-card__text">{card.name}</p>
      </div>
    </div>
  )
}
