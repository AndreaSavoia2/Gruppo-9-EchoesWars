import { useEffect, useState } from 'react'
import { useLanguage } from '../../i18n/LanguageContext'
import { COST_RANGES, NO_FILTERS, filterCards } from './cardFilters'
import './CardFiltersModal.scss'

const RARITY_ORDER = ['Comune', 'Rara', 'Leggendaria']
const VISIBLE_ABILITIES = 6

/**
 * "Filtra la collezione": panel that slides up from the bottom (mobile) or window in the middle (desktop)
 *
 * @param {object} props - the component props
 * @param {object[]} props.cardList - the cards to filter
 * @param {object} props.filters - the filters applied now
 * @param {Function} props.onApply
 * @param {Function} props.onClose
 * @returns {JSX.Element}
 */
export default function CardFiltersModal({ cardList, filters, onApply, onClose }) {
  const { t, label } = useLanguage()
  const [draft, setDraft] = useState(filters)
  const [allAbilities, setAllAbilities] = useState(false)

  // The possible values are taken from the cards you own
  const unique = (field) => [...new Set(cardList.map((card) => card[field]))]
  const sections = [
    { key: 'school', title: t('filters.school'), options: unique('school').sort() },
    { key: 'rarity', title: t('filters.rarity'), options: RARITY_ORDER.filter((r) => unique('rarity').includes(r)) },
    { key: 'cost', title: t('filters.cost'), options: COST_RANGES.map((f) => f.label) },
    { key: 'ability', title: t('filters.ability'), options: unique('ability').sort() },
  ]

  const results = filterCards(cardList, draft).length

  useEffect(() => {
    const onKey = (event) => event.key === 'Escape' && onClose()
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [onClose])

  /** Adds or removes a value from one section of the draft. */
  function toggle(key, value) {
    const values = draft[key]
    setDraft({ ...draft, [key]: values.includes(value) ? values.filter((v) => v !== value) : [...values, value] })
  }

  return (
    <div className="card-filters-modal">
      <button type="button" aria-label={t('cardFiltersModal.closeTheFilters')} onClick={onClose} className="card-filters-modal__button" />
      <div
        role="dialog"
        aria-modal="true"
        aria-labelledby="filters-title"
        className="card-filters-modal__column"
      >
        <div className="card-filters-modal__column-2">
          <span aria-hidden="true" className="card-filters-modal__label" />
          <div className="card-filters-modal__row">
            <h2 id="filters-title" className="card-filters-modal__heading">{t('cardFiltersModal.filterTheCollection')}</h2>
            <button type="button" onClick={onClose} aria-label={t('cardFiltersModal.close')} className="card-filters-modal__button-2">
              ✕
            </button>
          </div>

          {sections.map(({ key, title, options }) => {
            const tooMany = key === 'ability' && options.length > VISIBLE_ABILITIES && !allAbilities
            const visibleItems = tooMany ? options.slice(0, VISIBLE_ABILITIES) : options
            return (
              <fieldset key={key} className="card-filters-modal__fieldset">
                <legend className="card-filters-modal__legend">
                  {title}
                  {draft[key].length > 0 && ` (${draft[key].length})`}
                </legend>
                <div className="card-filters-modal__grid">
                  {visibleItems.map((option) => {
                    const isSelected = draft[key].includes(option)
                    return (
                      <label
                        key={option}
                        className={`card-filters-modal__label-2 ${isSelected ? 'card-filters-modal__label-2--is-selected' : ''}`}
                      >
                        <input type="checkbox" checked={isSelected} onChange={() => toggle(key, option)} className="peer visually-hidden" />
                        <span
                          className={`card-filters-modal__label-3 ${
                            isSelected ? 'card-filters-modal__label-3--is-selected' : 'card-filters-modal__label-3--not-is-selected'
                          }`}
                        >
                          {isSelected && <img src="/icons/checkbox.svg" alt="" className="card-filters-modal__icon" />}
                        </span>
                        {label(option)}
                      </label>
                    )
                  })}
                </div>
                {tooMany && (
                  <button type="button" onClick={() => setAllAbilities(true)} className="card-filters-modal__button-3">{t('cardFiltersModal.showAll', { count: options.length })}</button>
                )}
              </fieldset>
            )
          })}
        </div>

        <div className="card-filters-modal__row-2">
          <button type="button" onClick={() => setDraft(NO_FILTERS)} className="card-filters-modal__button-4">{t('cardFiltersModal.reset')}</button>
          <button type="button" onClick={() => onApply(draft)} className="card-filters-modal__button-5">{results === 1 ? t('filters.showOneCard') : t('filters.showCards', { count: results })}
          </button>
        </div>
      </div>
    </div>
  )
}
