import { useLanguage } from '../../i18n/LanguageContext'
import { useState } from 'react'
import './Filter.scss'

/**
 * A drop-down filter: the button and its menu with the options.
 * label: "Scuola" · options: ["Guerrieri", "Maghi", ...] · chosen: the applied values
 * isOpen / onOpen / onClose: the parent decides which filter is open (one at a time)
 * onApply(values): confirms the choice
 * single = true → only ONE value can be chosen (radio dots, e.g. "Ordina"); title = text at the top of the menu
 *
 * @param {object} props - the component props
 * @param {string} props.label
 * @param {string} [props.title=label]
 * @param {boolean} [props.single=false]
 * @param {string[]} [props.options=[]]
 * @param {string[]} props.chosen
 * @param {boolean} props.isOpen
 * @param {Function} props.onOpen
 * @param {Function} props.onClose
 * @param {Function} props.onApply
 * @returns {JSX.Element}
 */
export default function Filter({ label, title = label, single = false, options = [], chosen, isOpen, onOpen, onClose, onApply }) {
  const { t, label: valueLabel } = useLanguage()
  // "Trial" choices while the menu is open: they become real only with "Applica" (apply)
  const [draft, setDraft] = useState(chosen)

  /** Opens the menu, starting from the applied values. */
  function openMenu() {
    setDraft(chosen)
    onOpen()
  }

  /** Adds or removes a value from the draft (only one value if single). */
  function toggle(value) {
    if (single) return setDraft([value])
    setDraft((before) => (before.includes(value) ? before.filter((v) => v !== value) : [...before, value]))
  }

  // Button text: "Scuola" · "Scuola: Maghi" · "Scuola: Maghi +1"
  let text = label
  if (chosen.length > 0) text = `${label}: ${chosen[0]}${chosen.length > 1 ? ` +${chosen.length - 1}` : ''}`

  let styleName = 'filter__toggle--closed' // closed
  if (chosen.length > 0) styleName = 'filter__toggle--applied' // applied
  if (isOpen) styleName = 'filter__toggle--open' // open

  return (
    <div className="filter">
      <button
        type="button"
        onClick={isOpen ? onClose : openMenu}
        aria-expanded={isOpen}
        className={`filter__button ${styleName}`}
      >
        {text}
        <img src={isOpen ? '/icons/arrow-up.svg' : '/icons/arrow-down.svg'} alt="" className="filter__icon" />
      </button>

      {isOpen && (
        <div
          role="dialog"
          aria-label={t('filter.filter', { label })}
          className="filter__column"
        >
          <p className="filter__text">{title}</p>

          {/* Many options (e.g. Abilities) → 2 columns */}
          <div className={`filter__grid ${options.length > 6 ? 'filter__grid--length' : 'filter__grid--not-length'}`}>
            {options.map((option) => {
              const isSelected = draft.includes(option)
              return (
                <label
                  key={option}
                  className={`filter__label ${
                    isSelected ? 'filter__label--is-selected' : ''
                  }`}
                >
                  {/* The real checkbox is hidden: we draw our own box */}
                  <input
                    type={single ? 'radio' : 'checkbox'}
                    name={single ? `filter-${label}` : undefined}
                    checked={isSelected}
                    onChange={() => toggle(option)}
                    className="peer visually-hidden"
                  />
                  {single ? (
                    // Radio dot (single choice)
                    <span className="filter__label-2">
                      {isSelected && <span className="filter__label-3" />}
                    </span>
                  ) : (
                    // Checkbox (multiple choice)
                    <span
                      className={`filter__label-4 ${
                        isSelected ? 'filter__label-4--is-selected' : 'filter__label-4--not-is-selected'
                      }`}
                    >
                      {isSelected && <img src="/icons/checkbox.svg" alt="" className="filter__icon-2" />}
                    </span>
                  )}
                  {valueLabel(option)}
                </label>
              )
            })}
          </div>

          <div className="filter__row">
            <button
              type="button"
              onClick={() => onApply(draft)}
              className="filter__button-2"
            >{t('filter.apply')}</button>
            {/* "Azzera" (reset) is not needed when only one value can be chosen (e.g. Ordina) */}
            {!single && (
              <button type="button" onClick={() => onApply([])} className="filter__button-3">{t('filter.reset')}</button>
            )}
          </div>
        </div>
      )}
    </div>
  )
}
