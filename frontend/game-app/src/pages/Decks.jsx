import { useEffect, useState } from 'react'
import AppLayout from '../components/AppLayout'
import PageHeader from '../components/PageHeader'
import { LinkButton } from '../components/Button'
import Skeleton from '../components/Skeleton'
import ErrorMessage from '../components/ErrorMessage'
import MatchDeck from '../components/MatchDeck'
import CollectionTabs from '../components/collection/CollectionTabs'
import Filter from '../components/collection/Filter'
import { useLanguage } from '../i18n/LanguageContext'
import { getDeckFilters, getDecks } from '../api/decks'
import './Decks.scss'

const FILTERS = [
  { key: 'school', label: 'filters.school' },
  { key: 'echo', label: 'filters.echo' },
  { key: 'sort', label: 'filters.sortShort', title: 'filters.sort', single: true },
]
const NO_FILTERS = { school: [], echo: [], sort: [] }

/**
 * /collection/decks — your decks
 *
 * @returns {JSX.Element}
 */
export default function Decks() {
  const { t } = useLanguage()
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
        <PageHeader title={t('decks.collection')} subtitle={t('decks.editOrCreateYour')} />

        <div className="decks__column-2">
          <CollectionTabs active="decks" />

          {/* Mobile: the counter sits between the tabs and the filters */}
          {data && (
            <p className="decks__text">
              {t('decks.ofDecks', { total: data.total, maximum: data.maximum })}</p>
          )}

          {!noDeck && (
            <div className={`decks__row ${openFilter ? 'decks__row--open' : ''}`}>
              {FILTERS.map(({ key, label, title, single }) => (
                <Filter
                  key={key}
                  label={t(label)}
                  title={title && t(title)}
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
            >{t('decks.createDeck')}</LinkButton>
          )}
        </div>

        {openFilter && (
          <button
            type="button"
            aria-label={t('decks.closeTheMenu')}
            onClick={() => setOpenFilter(null)}
            className="decks__button-2"
          />
        )}

        {/* Desktop: counter above the grid */}
        {data && !noDeck && (
          <p className="decks__text-2">
            {t('decks.ofDecks', { total: data.total, maximum: data.maximum })}
            {!isFull && t('decks.canCreateMore', { count: data.maximum - data.total })}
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
        {data && !noDeck && data.decks.length === 0 && <p>{t('decks.noDeckMatchesThe')}</p>}

        {noDeck && <NoDeck />}

        {data && !noDeck && (
          <p className="decks__caption">{t('decks.youCanHaveUp', { maximum: data.maximum })}</p>
        )}
      </div>
    </AppLayout>
  )
}

/**
 * You have no deck yet
 *
 * @returns {JSX.Element}
 */
function NoDeck() {
  const { t } = useLanguage()
  return (
    <div className="decks__no-deck">
      <span aria-hidden="true" className="decks__no-deck-title">
        🂠
      </span>
      <h2 className="decks__no-deck-heading">{t('decks.youHaveNoDeck')}</h2>
      <p>{t('decks.aDeckHas30')}</p>
      <LinkButton to="/collection/decks/new" className="decks__no-deck-button">{t('decks.createYourFirstDeck')}</LinkButton>
    </div>
  )
}
