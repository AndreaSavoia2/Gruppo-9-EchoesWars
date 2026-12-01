import { useEffect, useState } from 'react'
import AppLayout from '../components/AppLayout'
import PageHeader from '../components/PageHeader'
import { LinkButton } from '../components/Button'
import Skeleton from '../components/Skeleton'
import ErrorMessage from '../components/ErrorMessage'
import MatchDeck from '../components/MatchDeck'
import CollectionTabs from '../components/collection/CollectionTabs'
import Filter from '../components/collection/Filter'
import { getDeckFilters, getDecks } from '../api/decks'
import './Decks.scss'

const FILTERS = [
  { key: 'school', label: 'Scuola' },
  { key: 'echo', label: 'Eco' },
  { key: 'sort', label: 'Ordina', title: 'Ordina per', single: true },
]
const NO_FILTERS = { school: [], echo: [], sort: [] }

/**
 * 5c · 5k · 5l · 5m · 5p / D4 · /collection/decks — your decks
 *
 * @returns {JSX.Element}
 */
export default function Decks() {
  const [filters, setFilters] = useState(NO_FILTERS)
  const [openFilter, setOpenFilter] = useState(null)

  const [data, setData] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)

  /** Downloads the decks that match the filters */
  async function loadDecks() {
    try {
      setData(await getDecks(filters))
      setError(null)
    } catch (err) {
      setError(err)
    } finally {
      setLoading(false)
    }
  }

  // [filters] = again every time the filters change
  useEffect(() => {
    loadDecks()
  }, [filters])

  // The possible values of every filter (they never change, so only once)
  const [options, setOptions] = useState(null)
  useEffect(() => {
    getDeckFilters().then(setOptions).catch(() => setOptions(null))
  }, [])

  // Esc key = close the menu of the open filter
  useEffect(() => {
    if (!openFilter) return
    const onKey = (event) => event.key === 'Escape' && setOpenFilter(null)
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [openFilter])

  const isFull = data && data.total >= data.maximum
  const noDeck = data?.total === 0

  return (
    <AppLayout activePage="collection" mobileBackground="/images/deck-background.png" desktopBackground="/images/deck-background-desktop.png">
      <div className="decks__column">
        <PageHeader title="Collezione" subtitle="Modifica o crea i tuoi mazzi." />

        <div className="decks__column-2">
          <CollectionTabs active="decks" />

          {/* 📱 Mobile: the counter sits between the tabs and the filters */}
          {data && (
            <p className="decks__text">
              {data.total} di {data.maximum} mazzi
            </p>
          )}

          {!noDeck && (
            <div className="decks__row">
              {FILTERS.map(({ key, label, title, single }) => (
                <Filter
                  key={key}
                  label={label}
                  title={title}
                  single={single}
                  options={options?.[key]}
                  chosen={filters[key]}
                  isOpen={openFilter === key}
                  onOpen={() => setOpenFilter(key)}
                  onClose={() => setOpenFilter(null)}
                  onApply={(values) => {
                    setFilters({ ...filters, [key]: values })
                    setOpenFilter(null)
                  }}
                />
              ))}
            </div>
          )}

          {!noDeck && (
            <LinkButton
              to="/collection/decks/new"
              aria-disabled={isFull}
              onClick={(event) => isFull && event.preventDefault()}
              className={`decks__button ${isFull ? 'decks__button--is-full' : ''}`}
            >
              + Crea mazzo
            </LinkButton>
          )}
        </div>

        {openFilter && (
          <button
            type="button"
            aria-label="Chiudi il menu"
            onClick={() => setOpenFilter(null)}
            className="decks__button-2"
          />
        )}

        {/* 💻 Desktop: counter above the grid */}
        {data && !noDeck && (
          <p className="decks__text-2">
            {data.total} di {data.maximum} mazzi
            {!isFull && ` · puoi crearne ancora ${data.maximum - data.total}`}
          </p>
        )}

        {loading && (
          <div className="decks__grid">
            {[1, 2, 3].map((n) => (
              <Skeleton key={n} className="decks__skeleton" />
            ))}
          </div>
        )}
        {error && <ErrorMessage />}

        {data?.decks.length > 0 && (
          <ul className="decks__list">
            {data.decks.map((deck) => (
              <li key={deck.id}>
                <MatchDeck deck={deck} path={`/collection/decks/${deck.id}`} />
              </li>
            ))}
          </ul>
        )}

        {/* There are decks, but none matches the filters */}
        {data && !noDeck && data.decks.length === 0 && <p>Nessun mazzo corrisponde ai filtri scelti.</p>}

        {noDeck && <NoDeck />}

        {data && !noDeck && (
          <p className="decks__caption">Puoi avere fino a {data.maximum} mazzi.</p>
        )}
      </div>
    </AppLayout>
  )
}

/**
 * 5p · You have no deck yet
 *
 * @returns {JSX.Element}
 */
function NoDeck() {
  return (
    <div className="decks__no-deck">
      <span aria-hidden="true" className="decks__no-deck-title">
        🂠
      </span>
      <h2 className="decks__no-deck-heading">Non hai ancora un mazzo</h2>
      <p>Un mazzo ha 30 carte di 2 Echi e costa al massimo 98 punti. Ti serve per giocare.</p>
      <LinkButton to="/collection/decks/new" className="decks__no-deck-button">
        Crea il tuo primo mazzo
      </LinkButton>
    </div>
  )
}
