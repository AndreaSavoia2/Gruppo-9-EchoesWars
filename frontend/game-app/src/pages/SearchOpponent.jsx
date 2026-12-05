import { useEffect, useState } from 'react'
import { useNavigate, useParams } from 'react-router'
import AppLayout from '../components/AppLayout'
import Button, { LinkButton } from '../components/Button'
import Matchup from '../components/match/Matchup'
import ErrorMessage from '../components/ErrorMessage'
import { useLanguage } from '../i18n/LanguageContext'
import { cancelSearch, getSearch } from '../api/matches'
import './SearchOpponent.scss'

// How often to ask the backend whether an opponent has been found
const WAIT_MS = 2000

/**
 * /play/search/:id · Looking for a random opponent (matchmaking).
 * Every 2 seconds it asks the backend how the search is going:
 *   SEARCHING → keep waiting · MATCHED → open the match · EXPIRED / CANCELLED → nobody found
 *
 * @returns {JSX.Element}
 */
export default function SearchOpponent() {
  const { t } = useLanguage()
  const { id } = useParams()
  const navigate = useNavigate()
  const [search, setSearch] = useState(null)
  const [error, setError] = useState(null)

  /** Asks the backend for the status of the search. */
  async function load() {
    try {
      setSearch(await getSearch(id))
      setError(null)
    } catch (err) {
      setError(err)
    }
  }

  // [id] = once when the page opens (and again if the search changes)
  useEffect(() => {
    load()
  }, [id])

  // Still searching → ask again in 2 seconds. "return" stops the timer if the page closes.
  useEffect(() => {
    if (search?.status !== 'SEARCHING') return
    const timer = setTimeout(load, WAIT_MS)
    return () => clearTimeout(timer)
  }, [search])

  // Opponent found → open the match (replace = this page does not stay in the browser history)
  useEffect(() => {
    if (search?.status === 'MATCHED' && search.matchId) {
      navigate(`/match/${search.matchId}`, { replace: true, state: { isNew: true } })
    }
  }, [search, navigate])

  /** Stops the search and goes back to the deck choice. */
  async function cancel() {
    try {
      await cancelSearch(id)
    } catch {
      // if it cannot be cancelled, the search expires by itself after 2 minutes
    }
    navigate('/play/random', { replace: true })
  }

  const nobody = search?.status === 'EXPIRED' || search?.status === 'CANCELLED'
  // While searching the menu is locked: leaving this page would lose the match
  const searching = !nobody

  return (
    <AppLayout activePage="play" mobileBackground="/images/play-background.png" hideMobileMenu lockMenu={searching}>
      <div className="search-opponent__column" aria-live="polite">
        <div className="search-opponent__column-2">
          <h1 className="search-opponent__title">{nobody ? t('searchOpponent.noOpponentFound') : t('searchOpponent.weAreLookingFor')}</h1>
          <p>
            {nobody
              ? t('searchOpponent.rightNowThereAre')
              : t('searchOpponent.itTakesAFew')}
          </p>
        </div>

        {!nobody && (
          <div className="search-opponent__box">
            <Matchup opponentInitials="?" />
          </div>
        )}

        {error && <ErrorMessage text={t('searchOpponent.cannotCheckTheSearch')} />}

        <div className="search-opponent__column-3">
          {nobody ? (
            <LinkButton to="/play/random">{t('searchOpponent.tryAgain')}</LinkButton>
          ) : (
            <Button variant="secondary" onClick={cancel}>{t('searchOpponent.cancelTheSearch')}</Button>
          )}
        </div>
      </div>
    </AppLayout>
  )
}
