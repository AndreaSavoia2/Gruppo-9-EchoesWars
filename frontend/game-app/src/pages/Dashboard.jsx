import { useEffect, useState } from 'react'
import { Link } from 'react-router'
import AppLayout from '../components/AppLayout'
import Chip from '../components/Chip'
import PlayButton from '../components/PlayButton'
import LegendaryProgress from '../components/LegendaryProgress'
import Panel from '../components/Panel'
import MatchRow from '../components/MatchRow'
import MissionRow from '../components/MissionRow'
import Skeleton from '../components/Skeleton'
import ErrorMessage from '../components/ErrorMessage'
import { useUser } from '../context/UserContext'
import { getDashboard } from '../api/dashboard'
import { useAutoRefresh } from '../hooks/useAutoRefresh'
import './Dashboard.scss'

/**
 * App Home: greeting, shortcuts, PLAY, recent matches and Echo Trials.
 *
 * @returns {JSX.Element}
 */
export default function Dashboard() {
  const { data: user, loading: userLoading } = useUser()
  const [data, setData] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)

  /** Downloads the Home data */
  async function load() {
    try {
      setData(await getDashboard())
      setError(null)
    } catch (err) {
      setError(err)
    } finally {
      setLoading(false)
    }
  }

  // [] = only once, when the page opens
  useEffect(() => {
    load()
  }, [])

  // Then again every 30 seconds while the page is open (new requests, matches, trials)
  useAutoRefresh(load, 30)

  return (
    <AppLayout activePage="play">
      <div className="dashboard__column">
        {/* Header: the name comes from the backend */}
        <div className="dashboard__column-2">
          {userLoading ? (
            <Skeleton className="dashboard__skeleton" />
          ) : (
            <h1 className="dashboard__title">Ciao{user ? `, ${user.name}` : ''}</h1>
          )}
          <p>La tua prossima sfida ti aspetta.</p>
        </div>

        {/* Shortcuts: the dot on "Richieste" (requests) only appears if there are new requests */}
        <div className="dashboard__row">
          <Chip text="Richieste" path="/requests" notification={data?.newRequests > 0} />
          <Chip text="Missioni" path="/missions" />
          <Chip text="Cronologia" path="/history" />
        </div>

        {/* Grid: on mobile only PLAY, on desktop PLAY + right column */}
        <div className="dashboard__row-2">
          <PlayButton className="dashboard__play-button" />

          <aside className="dashboard__aside">
            {loading && <LoadingColumn />}
            {error && <ErrorMessage />}
            {data && <DataColumn data={data} />}
          </aside>
        </div>
      </div>
    </AppLayout>
  )
}

/**
 * Right column once the data has arrived
 *
 * @param {object} props - the component props
 * @param {object} props.data
 * @returns {JSX.Element}
 */
function DataColumn({ data }) {
  const { legendary, recentMatches, trials } = data

  return (
    <>
      {legendary && <LegendaryProgress packs={legendary.packs} total={legendary.total} />}

      <Panel title="Ultime partite">
        {/* null = the backend has no matches yet */}
        {!recentMatches ? (
          <p className="dashboard__data-column-text">Presto disponibile.</p>
        ) : recentMatches.length === 0 ? (
          <p>Non hai ancora giocato partite.</p>
        ) : (
          recentMatches.map((match) => (
            <MatchRow
              key={match.id}
              outcome={match.outcome}
              opponent={match.opponent}
              detail={match.detail}
              path={`/match/${match.id}/details`}
            />
          ))
        )}
        <Link to="/history" className="dashboard__data-column-link">
          Vedi tutta la cronologia
        </Link>
      </Panel>

      <Panel title={trials ? `Prove degli Echi · ${trials.completedCount}/${trials.totals}` : 'Prove degli Echi'}>
        {/* null = the backend has no Echo Trials yet */}
        {!trials && <p className="dashboard__data-column-text-2">Presto disponibile.</p>}
        {trials?.highlighted.map((trial) => (
          <MissionRow
            key={trial.id}
            title={trial.title}
            reward={trial.reward}
            progress={trial.progress}
            total={trial.total}
          />
        ))}
        <Link to="/missions" className="dashboard__data-column-link-2">
          Vedi tutte le Prove
        </Link>
      </Panel>
    </>
  )
}

/**
 * Right column while we wait for the backend: pulsing rectangles
 *
 * @returns {JSX.Element}
 */
function LoadingColumn() {
  return (
    <>
      <span className="visually-hidden">Caricamento in corso…</span>
      <Skeleton className="dashboard__loading-column-skeleton" />
      <Skeleton className="dashboard__loading-column-skeleton-2" />
      <Skeleton className="dashboard__loading-column-skeleton-3" />
    </>
  )
}
