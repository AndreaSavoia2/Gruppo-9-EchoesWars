import { useLanguage } from '../i18n/LanguageContext'
import { useEffect, useRef } from 'react'
import './Modal.scss'

/**
 * Window in the foreground with a dark veil behind (e.g. "Convertire 10 copie?").
 * It closes with: tap on the veil · Esc key · onClose called by a button inside.
 *
 * @param {object} props - the component props
 * @param {string} props.title
 * @param {Function} props.onClose
 * @param {React.ReactNode} props.children
 * @returns {JSX.Element}
 */
export default function Modal({ title, onClose, children }) {
  const { t } = useLanguage()
  const popup = useRef(null)

  // [] = only once, when the window opens: moves the keyboard focus inside it (first field or button)
  useEffect(() => {
    popup.current?.querySelector('input, button')?.focus()
  }, [])

  // The Esc key closes the window. "return" removes the listener when the window closes.
  useEffect(() => {
    const onKey = (event) => event.key === 'Escape' && onClose()
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [onClose])

  return (
    <div className="modal">
      <button
        type="button"
        aria-label={t('modal.close')}
        onClick={onClose}
        className="modal__button"
      />
      <div
        ref={popup}
        role="dialog"
        aria-modal="true"
        aria-labelledby="modal-title"
        className="modal__column"
      >
        <h2 id="modal-title" className="modal__heading">
          {title}
        </h2>
        {children}
      </div>
    </div>
  )
}
