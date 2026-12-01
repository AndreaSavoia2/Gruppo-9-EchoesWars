import { useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router'
import AppLayout from '../components/AppLayout'
import PageHeader from '../components/PageHeader'
import Tabs from '../components/Tabs'
import MatchRow from '../components/MatchRow'
import Skeleton from '../components/Skeleton'
import ErrorMessage from '../components/ErrorMessage'
import { getMatchHistory } from '../api/progress'
import './MatchHistory.scss'

const tabs = [
  { id: 'all', label: 'Tutte', path: '/history' },
  { id: 'victory', label: 'Vittorie', path: '/history?outcome=victory' },
  { id: 'defeat', label: 'Sconfitte', path: '/history?outcome=defeat' },
  { id: 'draw', label: 'Pareggi', path: '/history?outcome=draw' },
]

/**
 * 2g / D13 · /history?outcome=victory|defeat|draw
 *
 * @returns {JSX.Element}
 */
export default function MatchHistory() {
  const [params] = useSearchParams()
  const outcome = params.get('outcome')
  const [matches, setMatches] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)

  /** Downloads the matches (all, or only one outcome) */
  async function load() {
    try {
      setMatches(await getMatchHistory(outcome))
      setError(null)
    } catch (err) {
      setError(err)
    } finally {
      setLoading(false)
    }
  }

  // [outcome] = again every time the chosen tab changes
  useEffect(() => {
    load()
  }, [outcome])

  return (
    <AppLayout activePage="play">
      <div className="match-history__column">
        <PageHeader title="Cronologia partite" subtitle="Le tue ultime sfide." />
        <Link to="/" className="match-history__link">
          ‹ Gioca
        </Link>

        <section className="match-history__section">
          <Link to="/" className="match-history__link-2">
            ‹ Gioca
          </Link>
          <Tabs tabs={tabs} active={outcome ?? 'all'} label="Filtra per esito" className="" />

          {loading && <Skeleton className="match-history__skeleton" />}
          {error && <ErrorMessage />}
          {matches?.length === 0 && <p>Nessuna partita da mostrare.</p>}

          {matches?.length > 0 && (
            <ul className="match-history__list">
              {matches.map((match) => (
                <li key={match.id}>
                  <MatchRow {...match} path={`/match/${match.id}/details`} />
                </li>
              ))}
            </ul>
          )}
        </section>
      </div>
    </AppLayout>
  )
}
