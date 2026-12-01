import { useEffect, useState } from 'react'
import AppLayout from '../components/AppLayout'
import Button from '../components/Button'
import Skeleton from '../components/Skeleton'
import ErrorMessage from '../components/ErrorMessage'
import CollectionTabs from '../components/collection/CollectionTabs'
import Filter from '../components/collection/Filter'
import CollectionCard from '../components/collection/CollectionCard'
import { getCollection, getCollectionFilters } from '../api/collection'
import './Collection.scss'

// The 4 filters: "key" = name used with the backend, "label" = text on the button
const FILTERS = [
  { key: 'school', label: 'Scuola' },
  { key: 'echo', label: 'Eco' },
  { key: 'rarity', label: 'Rarità' },
  { key: 'ability', label: 'Abilità' },
]
const NO_FILTERS = { school: [], echo: [], rarity: [], ability: [] }

/**
 * 5 · 5f-5j · 5o / D3 · /collection — the owned cards, with the filters
 *
 * @returns {JSX.Element}
 */
export default function Collection() {
  const [filters, setFilters] = useState(NO_FILTERS)
  const [openFilter, setOpenFilter] = useState(null) // e.g. 'school', or null

  const [data, setData] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)

  /** Downloads the cards that match the filters */
  async function loadCards() {
    try {
      setData(await getCollection(filters))
      setError(null)
    } catch (err) {
      setError(err)
    } finally {
      setLoading(false)
    }
  }

  // [filters] = again every time the filters change
  useEffect(() => {
    loadCards()
  }, [filters])

  // The possible values of every filter (they never change, so only once)
  const [options, setOptions] = useState(null)
  useEffect(() => {
    getCollectionFilters().then(setOptions).catch(() => setOptions(null))
  }, [])

  const activeFilters = Object.values(filters).some((values) => values.length > 0)

  // Esc key = close the menu of the open filter
  useEffect(() => {
    if (!openFilter) return
    const onKey = (event) => event.key === 'Escape' && setOpenFilter(null)
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [openFilter])

  /** Applies the values chosen in one filter. */
  function apply(key, values) {
    setFilters({ ...filters, [key]: values })
    setOpenFilter(null)
  }

  /** Removes all the filters. */
  function resetAll() {
    setFilters(NO_FILTERS)
  }

  return (
    <AppLayout activePage="collection" mobileBackground={null} desktopBackground="/images/collection-background.png">
      <div className="collection__column">
        {/* Header: on mobile with the library image behind */}
        <div className="collection__column-2">
          <div aria-hidden="true" className="collection__box">
            <img src="/images/collection-background.png" alt="" className="collection__image" />
            <div className="collection__box-2" />
          </div>
          <h1 className="collection__title">Collezione</h1>
          {data ? (
            <p className="collection__text">{data.total} carte nella tua collezione</p>
          ) : (
            <Skeleton className="collection__skeleton" />
          )}
        </div>

        <div className="collection__column-3">
          <CollectionTabs active="cards" />

          {/* Filters. "z-30" keeps them above the dark veil when a menu is open */}
          <div className="collection__row">
            {FILTERS.map(({ key, label }) => (
              <Filter
                key={key}
                label={label}
                options={options?.[key]}
                chosen={filters[key]}
                isOpen={openFilter === key}
                onOpen={() => setOpenFilter(key)}
                onClose={() => setOpenFilter(null)}
                onApply={(values) => apply(key, values)}
              />
            ))}
          </div>
        </div>

        {/* Dark veil behind the open menu: tap it to close */}
        {openFilter && (
          <button
            type="button"
            aria-label="Chiudi il menu"
            onClick={() => setOpenFilter(null)}
            className="collection__button"
          />
        )}

        {activeFilters && data && (
          <div className="collection__row-2">
            <p>{data.foundCards} carte trovate</p>
            <button type="button" onClick={resetAll} className="collection__button-2">
              <span aria-hidden="true">✕</span> Azzera filtri
            </button>
          </div>
        )}

        {loading && (
          <div className="collection__grid">
            {[1, 2, 3, 4, 5, 6].map((n) => (
              <Skeleton key={n} className="collection__skeleton-2" />
            ))}
          </div>
        )}
        {error && <ErrorMessage />}

        {data?.cardList.length > 0 && (
          <ul className="collection__list">
            {data.cardList.map((card) => (
              <li key={card.id}>
                <CollectionCard card={card} />
              </li>
            ))}
          </ul>
        )}

        {data?.cardList.length === 0 && <NoResults onReset={resetAll} activeFilters={activeFilters} />}
      </div>
    </AppLayout>
  )
}

/**
 * 5o · No card found
 *
 * @param {object} props - the component props
 * @param {Function} props.onReset
 * @param {boolean} props.activeFilters
 * @returns {JSX.Element}
 */
function NoResults({ onReset, activeFilters }) {
  return (
    <div className="collection__no-results">
      <span aria-hidden="true" className="collection__no-results-label">
        🔍
      </span>
      <h2 className="collection__no-results-heading">Nessuna carta trovata</h2>
      <p>
        {activeFilters
          ? 'Nessuna carta della tua collezione corrisponde ai filtri scelti.'
          : 'La tua collezione è ancora vuota.'}
      </p>
      {activeFilters && (
        <Button variant="secondary" onClick={onReset}>
          Azzera filtri
        </Button>
      )}
    </div>
  )
}
