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
import { useLanguage } from '../i18n/LanguageContext'
import { TRADE_RULES } from '../data/rules'
import './ConfirmTrade.scss'

/**
 * /trades/:id — confirmation of a received proposal, then "Scambio completato"
 *
 * @returns {JSX.Element}
 */
export default function ConfirmTrade() {
  const { t } = useLanguage()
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
      setAction({ inProgress: false, error: t('api.actionFailed') })
    }
  }

  return (
    <AppLayout activePage="trades">
      <div className="confirm-trade__column">
        {loading && <Skeleton className="confirm-trade__skeleton" />}
        {error && <ErrorMessage text={t('confirmTrade.cannotLoadTheProposal')} />}

        {proposal && !done && (
          <>
            <PageHeader title={t('confirmTrade.confirmTrade')} subtitle={t('confirmTrade.proposalFrom', { name: proposal.friend.name })} />
            <div className="confirm-trade__column-2">
              <Notice kind="info" withBar>{t('confirmTrade.afterThisTradeYou', { pauseHours: TRADE_RULES.pauseHours })}</Notice>
              <div className="confirm-trade__box">
                <CardPair
                  left={{ label: t('confirmTrade.youGet'), card: proposal.offered, align: 'start' }}
                  right={{ label: t('confirmTrade.youGive'), card: proposal.request, align: 'end' }}
                  compact
                />
              </div>
              <div className="confirm-trade__row">
                <Button onClick={() => run(acceptTrade, () => setDone(true))} disabled={action.inProgress} className="confirm-trade__button">{t('confirmTrade.acceptTrade')}</Button>
                <Button variant="secondary" onClick={() => run(declineTrade, () => navigate('/trades'))} disabled={action.inProgress} className="confirm-trade__button-2">{t('confirmTrade.decline')}</Button>
              </div>
              {action.error && <ErrorMessage text={action.error} />}
            </div>
          </>
        )}

        {proposal && done && (
          <>
            <PageHeader title={t('confirmTrade.tradeCompleted')} subtitle={t('confirmTrade.theCardsAreIn')} />
            <div className="confirm-trade__column-3" aria-live="polite">
              <Notice kind="success" withBar>{t('confirmTrade.tradeCompletedTradesStop', { pauseHours: TRADE_RULES.pauseHours })}</Notice>
              <div className="confirm-trade__box-2">
                <CardPair
                  left={{ label: t('confirmTrade.nowItIsYours'), card: proposal.offered, align: 'start' }}
                  right={{ label: t('confirmTrade.nowItBelongsTo', { name: proposal.friend.name }), card: proposal.request, align: 'end' }}
                  symbol="✓"
                  compact
                />
              </div>
              <LinkButton to="/trades">{t('confirmTrade.backToTrades')}</LinkButton>
            </div>
          </>
        )}
      </div>
    </AppLayout>
  )
}
