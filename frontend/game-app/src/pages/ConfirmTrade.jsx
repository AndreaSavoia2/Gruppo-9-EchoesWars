import { useEffect, useState } from 'react'
import { useNavigate, useParams } from 'react-router'
import AppLayout from '../components/AppLayout'
import PageHeader from '../components/PageHeader'
import Notice from '../components/Notice'
import Button, { LinkButton } from '../components/Button'
import Skeleton from '../components/Skeleton'
import ErrorMessage from '../components/ErrorMessage'
import CardPair from '../components/trades/CardPair'
import { acceptTrade, getTrade, declineTrade } from '../api/trades'
import { useUser } from '../context/UserContext'
import { TRADE_RULES } from '../data/rules'
import './ConfirmTrade.scss'

/**
 * 10h · 10i · /trades/:id — confirmation of a received proposal, then "Scambio completato"
 *
 * @returns {JSX.Element}
 */
export default function ConfirmTrade() {
  const { reloadNotifications } = useUser()
  const { id } = useParams()
  const navigate = useNavigate()
  const [proposal, setProposal] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)

  /** Downloads the trade proposal from the backend */
  async function load() {
    try {
      setProposal(await getTrade(id))
      setError(null)
    } catch (err) {
      setError(err)
    } finally {
      setLoading(false)
    }
  }

  // [id] = again every time id changes
  useEffect(() => {
    load()
  }, [id])
  const [done, setDone] = useState(false)
  const [action, setAction] = useState({ inProgress: false, error: null })

  /** Runs an action (accept / decline) and then the "after" step. */
  async function run(fn, after) {
    setAction({ inProgress: true, error: null })
    try {
      await fn(id)
      reloadNotifications() // the purple dot on "Scambi" updates straight away
      after()
    } catch {
      setAction({ inProgress: false, error: 'Operazione non riuscita. Riprova.' })
    }
  }

  return (
    <AppLayout activePage="trades">
      <div className="confirm-trade__column">
        {loading && <Skeleton className="confirm-trade__skeleton" />}
        {error && <ErrorMessage text="Impossibile caricare la proposta." />}

        {proposal && !done && (
          <>
            <PageHeader title="Conferma scambio" subtitle={`Proposta di ${proposal.friend.name}`} />
            <div className="confirm-trade__column-2">
              <Notice kind="info" withBar>
                Dopo questo scambio dovrai aspettare {TRADE_RULES.pauseHours} ore per il prossimo.
              </Notice>
              <div className="confirm-trade__box">
                <CardPair
                  left={{ label: 'Ricevi', card: proposal.offered, align: 'start' }}
                  right={{ label: 'Dai', card: proposal.request, align: 'end' }}
                  compact
                />
              </div>
              <div className="confirm-trade__row">
                <Button onClick={() => run(acceptTrade, () => setDone(true))} disabled={action.inProgress} className="confirm-trade__button">
                  Accetta scambio
                </Button>
                <Button variant="secondary" onClick={() => run(declineTrade, () => navigate('/trades'))} disabled={action.inProgress} className="confirm-trade__button-2">
                  Rifiuta
                </Button>
              </div>
              {action.error && <ErrorMessage text={action.error} />}
            </div>
          </>
        )}

        {proposal && done && (
          <>
            <PageHeader title="Scambio completato" subtitle="Le carte sono nelle vostre collezioni." />
            <div className="confirm-trade__column-3" aria-live="polite">
              <Notice kind="success" withBar>
                Scambio completato. Gli scambi si fermano per {TRADE_RULES.pauseHours} ore: potrai farne un altro dopo.
              </Notice>
              <div className="confirm-trade__box-2">
                <CardPair
                  left={{ label: 'Ora è tua', card: proposal.offered, align: 'start' }}
                  right={{ label: `Ora è di ${proposal.friend.name}`, card: proposal.request, align: 'end' }}
                  symbol="✓"
                  compact
                />
              </div>
              <LinkButton to="/trades">Torna agli scambi</LinkButton>
            </div>
          </>
        )}
      </div>
    </AppLayout>
  )
}
