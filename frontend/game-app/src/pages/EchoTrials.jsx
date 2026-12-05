import { useEffect, useState } from 'react'
import { Link } from 'react-router'
import AppLayout from '../components/AppLayout'
import PageHeader from '../components/PageHeader'
import Notice from '../components/Notice'
import MissionRow from '../components/MissionRow'
import Skeleton from '../components/Skeleton'
import ErrorMessage from '../components/ErrorMessage'
import { useLanguage } from '../i18n/LanguageContext'
import { getTrials } from '../api/progress'
import './EchoTrials.scss'

const VISIBLE = 4 // how many trials to show before "Mostra tutte" (show all)

/**
 * /missions
 *
 * @returns {JSX.Element}
 */
export default function EchoTrials() {
  const { t } = useLanguage()
  const [data, setData] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)

  /** Downloads the trials (the backend adds the credits by itself when a trial is completed). */
  async function load() {
    try {
      setData(await getTrials())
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
  const [all, setAll] = useState(false)

  const trials = data ? (all ? data.trials : data.trials.slice(0, VISIBLE)) : []

  return (
    <AppLayout activePage="play">
      <div className="echo-trials__column">
        <PageHeader title={t('echoTrials.echoTrials')} subtitle={t('echoTrials.theSameGoalsFor')}>
          <Link to="/" className="echo-trials__link">{t('echoTrials.play')}</Link>
        </PageHeader>

        {loading && <Skeleton className="echo-trials__skeleton" />}
        {error && <ErrorMessage />}

        {data && (
          <section className="echo-trials__section">
            <h2 className="echo-trials__heading">{t('echoTrials.echoTrials2', { completedCount: data.completedCount, totals: data.totals })}
            </h2>
            <Notice kind="info" icon="">
              {t('echoTrials.ofTrialsCompletedOf', { completedCount: data.completedCount, totals: data.totals, creditsGained: data.creditsGained, totalCredits: data.totalCredits })}</Notice>
            <ul className="echo-trials__list">
              {trials.map((trial) => (
                <li key={trial.id}>
                  <MissionRow {...trial} />
                </li>
              ))}
            </ul>
            {!all && data.trials.length > VISIBLE && (
              <button type="button" onClick={() => setAll(true)} className="echo-trials__button">{t('echoTrials.showAllTheTrials', { count: data.trials.length })}</button>
            )}
          </section>
        )}
      </div>
    </AppLayout>
  )
}
