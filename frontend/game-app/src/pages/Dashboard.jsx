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
import { useLanguage } from '../i18n/LanguageContext'
import { useAutoRefresh } from '../hooks/useAutoRefresh'
import './Dashboard.scss'

/**
 * App Home: greeting, shortcuts, PLAY, recent matches and Echo Trials.
 *
 * @returns {JSX.Element}
 */
export default function Dashboard() {
  const { t } = useLanguage()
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
            <h1 className="dashboard__title">{t('dashboard.hello')}{user ? `, ${user.name}` : ''}</h1>
          )}
          <p>{t('dashboard.yourNextChallengeIs')}</p>
        </div>

        {/* Shortcuts: the dot on "Richieste" (requests) only appears if there are new requests */}
        <div className="dashboard__row">
          <Chip text={t('dashboard.requests')} path="/requests" notification={data?.newRequests > 0} />
          <Chip text={t('dashboard.missions')} path="/missions" />
          <Chip text={t('dashboard.history')} path="/history" />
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
  const { t } = useLanguage()
  const { legendary, recentMatches, trials } = data

  return (
    <>
      {legendary && <LegendaryProgress packs={legendary.packs} total={legendary.total} />}

      <Panel title={t('dashboard.latestMatches')}>
        {/* null = the backend has no matches yet */}
        {!recentMatches ? (
          <p className="dashboard__data-column-text">{t('dashboard.comingSoon')}</p>
        ) : recentMatches.length === 0 ? (
          <p>{t('dashboard.youHaveNotPlayed')}</p>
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
        <Link to="/history" className="dashboard__data-column-link">{t('dashboard.seeTheWholeHistory')}</Link>
      </Panel>

      <Panel title={trials ? t('dashboard.echoTrials', { completedCount: trials.completedCount, totals: trials.totals }) : t('dashboard.echoTrials2')}>
        {/* null = the backend has no Echo Trials yet */}
        {!trials && <p className="dashboard__data-column-text-2">{t('dashboard.comingSoon')}</p>}
        {trials?.highlighted.map((trial) => (
          <MissionRow
            key={trial.id}
            title={trial.title}
            reward={trial.reward}
            progress={trial.progress}
            total={trial.total}
          />
        ))}
        <Link to="/missions" className="dashboard__data-column-link-2">{t('dashboard.seeAllTheTrials')}</Link>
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
  const { t } = useLanguage()
  return (
    <>
      <span className="visually-hidden">{t('dashboard.loading')}</span>
      <Skeleton className="dashboard__loading-column-skeleton" />
      <Skeleton className="dashboard__loading-column-skeleton-2" />
      <Skeleton className="dashboard__loading-column-skeleton-3" />
    </>
  )
}
