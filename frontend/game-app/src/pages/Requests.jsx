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
import { useAutoRefresh } from '../hooks/useAutoRefresh'
import './Requests.scss'

/**
 * R1-R6 / D15 · /requests?tab=all|friendship|challenges
 *
 * @returns {JSX.Element}
 */
export default function Requests() {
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
    { id: 'all', label: `Tutte (${total})`, path: '/requests' },
    { id: 'friendship', label: `Amicizia (${counting('friendship')})`, path: '/requests?tab=friendship' },
    { id: 'challenges', label: `Sfide (${counting('challenge')})`, path: '/requests?tab=challenges' },
  ]
  const visibleItems = requests?.filter((r) => tab === 'all' || (tab === 'challenges' ? r.kind === 'challenge' : r.kind === tab)) ?? []

  let subtitle = ' '
  if (requests) subtitle = total === 0 ? 'Nessuna richiesta in attesa' : `Hai ${total} ${total === 1 ? 'richiesta' : 'richieste'} da gestire`

  return (
    <AppLayout activePage="play">
      <div className="requests__column">
        <PageHeader title="Richieste" subtitle={subtitle}>
          <Link to="/" className="requests__link">
            ‹ Home
          </Link>
        </PageHeader>
        <Link to="/" className="requests__link-2">
          ‹ Home
        </Link>

        <Tabs tabs={tabs} active={tab} label="Tipi di richiesta" className="requests__tabs" />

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
            <h2 className="requests__heading">Nessuna richiesta</h2>
            <p>Qui trovi le richieste di amicizia e le sfide che ricevi.</p>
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
