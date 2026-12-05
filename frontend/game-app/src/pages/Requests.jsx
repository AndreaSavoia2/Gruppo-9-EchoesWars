import { useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router'
import AppLayout from '../components/AppLayout'
import PageHeader from '../components/PageHeader'
import Tabs from '../components/Tabs'
import Notice from '../components/Notice'
import Skeleton from '../components/Skeleton'
import ErrorMessage from '../components/ErrorMessage'
import RequestCard from '../components/friends/RequestCard'
import { useRequestAction } from '../hooks/useRequestAction'
import { getRequests } from '../api/requests'
import { useLanguage } from '../i18n/LanguageContext'
import { useAutoRefresh } from '../hooks/useAutoRefresh'
import './Requests.scss'

/**
 * /requests?tab=all|friendship|challenges
 *
 * @returns {JSX.Element}
 */
export default function Requests() {
  const { t } = useLanguage()
  const [params] = useSearchParams()
  const tab = params.get('tab') ?? 'all'
  const [requests, setRequests] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)

  /** Downloads the received requests. It is called again after accepting or declining one. */
  async function load() {
    try {
      setRequests(await getRequests())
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

  // Then again every 20 seconds while the page is open (new requests)
  useAutoRefresh(load, 20)

  const { message, accept, decline } = useRequestAction(load)

  const counting = (kind) => requests?.filter((r) => r.kind === kind).length ?? 0
  const total = requests?.length ?? 0
  const tabs = [
    { id: 'all', label: t('requests.tabAll', { count: total }), path: '/requests' },
    { id: 'friendship', label: t('requests.tabFriendship', { count: counting('friendship') }), path: '/requests?tab=friendship' },
    { id: 'challenges', label: t('requests.tabChallenges', { count: counting('challenge') }), path: '/requests?tab=challenges' },
  ]
  const visibleItems = requests?.filter((r) => tab === 'all' || (tab === 'challenges' ? r.kind === 'challenge' : r.kind === tab)) ?? []

  let subtitle = ' '
  if (requests) subtitle = total === 0 ? t('requests.noneWaiting') : total === 1 ? t('requests.oneToHandle') : t('requests.manyToHandle', { count: total })

  return (
    <AppLayout activePage="play">
      <div className="requests__column">
        <PageHeader title={t('requests.requests')} subtitle={subtitle}>
          <Link to="/" className="requests__link">{t('requests.home')}</Link>
        </PageHeader>
        <Link to="/" className="requests__link-2">{t('requests.home')}</Link>

        <Tabs tabs={tabs} active={tab} label={t('requests.requestTypes')} className="requests__tabs" />

        {message && (
          <Notice kind={message.kind} icon={message.kind === 'info' ? '' : undefined}>
            {message.text}
          </Notice>
        )}

        {loading && <Skeleton className="requests__skeleton" />}
        {error && <ErrorMessage />}

        {requests && visibleItems.length === 0 && (
          <div className="requests__column-2">
            <span aria-hidden="true" className="requests__label">📭</span>
            <h2 className="requests__heading">{t('requests.noRequests')}</h2>
            <p>{t('requests.hereYouFindThe')}</p>
          </div>
        )}

        {visibleItems.length > 0 && (
          <ul className="requests__list">
            {visibleItems.map((request) => (
              <li key={request.id}>
                <RequestCard request={request} onAccept={() => accept(request)} onDecline={() => decline(request)} />
              </li>
            ))}
          </ul>
        )}
      </div>
    </AppLayout>
  )
}
