import { useEffect, useState } from 'react'
import { useNavigate, useParams } from 'react-router'
import AppLayout from '../components/AppLayout'
import Button, { LinkButton } from '../components/Button'
import Matchup from '../components/match/Matchup'
import ErrorMessage from '../components/ErrorMessage'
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

  return (
    <AppLayout activePage="play" mobileBackground="/images/play-background.png" hideMobileMenu>
      <div className="search-opponent__column" aria-live="polite">
        <div className="search-opponent__column-2">
          <h1 className="search-opponent__title">{nobody ? 'Nessun avversario trovato' : 'Cerchiamo un avversario'}</h1>
          <p>
            {nobody
              ? 'In questo momento non ci sono altri giocatori in cerca di una partita. Riprova tra poco.'
              : 'Ci vogliono pochi secondi: appena troviamo un avversario parte la battaglia.'}
          </p>
        </div>

        {!nobody && (
          <div className="search-opponent__box">
            <Matchup opponentInitials="?" />
          </div>
        )}

        {error && <ErrorMessage text="Impossibile controllare la ricerca. Riprova più tardi." />}

        <div className="search-opponent__column-3">
          {nobody ? (
            <LinkButton to="/play/random">Riprova</LinkButton>
          ) : (
            <Button variant="secondary" onClick={cancel}>
              Annulla la ricerca
            </Button>
          )}
        </div>
      </div>
    </AppLayout>
  )
}
