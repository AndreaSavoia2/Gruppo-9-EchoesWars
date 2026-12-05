import { useEffect, useState } from 'react'
import { useNavigate, useSearchParams } from 'react-router'
import AppLayout from '../components/AppLayout'
import PageHeader from '../components/PageHeader'
import Tabs from '../components/Tabs'
import Notice from '../components/Notice'
import Modal from '../components/Modal'
import Button, { LinkButton } from '../components/Button'
import Skeleton from '../components/Skeleton'
import ErrorMessage from '../components/ErrorMessage'
import CardPair from '../components/trades/CardPair'
import { cancelProposal, getTrades, declineTrade } from '../api/trades'
import { TRADE_RULES } from '../data/rules'
import { timeLeft } from '../utils/text'
import { useAutoRefresh } from '../hooks/useAutoRefresh'
import { useLanguage } from '../i18n/LanguageContext'
import { useUser } from '../context/UserContext'
import './Trades.scss'

const statusLabels = { accepted: 'trades.statusAccepted', declined: 'trades.statusDeclined', expired: 'trades.statusExpired', cancelled: 'trades.statusCancelled' }

/**
 * /trades?tab=received|sent|history
 *
 * @returns {JSX.Element}
 */
export default function Trades() {
  const { t } = useLanguage()
  const { reloadNotifications } = useUser()
  const [params] = useSearchParams()
  const tab = params.get('tab') ?? 'received'
  const [data, setData] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)

  /** Downloads the trades. It is called again after declining or cancelling a proposal. */
  async function load() {
    try {
      setData(await getTrades())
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

  // Then again every 30 seconds while the page is open (new proposals)
  useAutoRefresh(load, 30)
  const [toCancel, setToCancel] = useState(null)
  const closeCancel = () => setToCancel(null)

  /** Declines a received proposal. */
  async function decline(id) {
    await declineTrade(id)
    load()
    reloadNotifications()
  }

  /** Cancels the proposal chosen in the confirmation window. */
  async function cancel() {
    await cancelProposal(toCancel.id)
    setToCancel(null)
    load()
  }

  // 10a · Echo Market still locked
  if (data?.isLocked) {
    return (
      <AppLayout activePage="trades">
        <div className="trades__column">
          <PageHeader title={t('trades.trades')} subtitle={t('trades.tradeCardsWithYour')} />
          <MarketLocked {...data.isLocked} />
        </div>
      </AppLayout>
    )
  }

  const isPaused = Boolean(data?.paused)
  const tabs = [
    { id: 'received', label: t('trades.tabReceived') + (data ? ` (${data.received.length})` : ''), path: '/trades' },
    { id: 'sent', label: t('trades.tabSent') + (data ? ` (${data.sent.length})` : ''), path: '/trades?tab=sent' },
    { id: 'history', label: t('trades.tabHistory'), path: '/trades?tab=history' },
  ]
  const itemList = data?.[tab] ?? []

  // No new proposal while paused, or if the backend says no (e.g. you already have an open proposal)
  const blocked = isPaused || data?.canPropose === false
  const newButton = (
    <LinkButton
      to="/trades/new"
      variant="secondary"
      aria-disabled={blocked}
      onClick={(event) => blocked && event.preventDefault()}
      className={`trades__button ${blocked ? 'trades__button--blocked' : ''}`}
    >{t('trades.newProposal')}</LinkButton>
  )

  return (
    <AppLayout activePage="trades">
      <div className="trades__column-2">
        <PageHeader title={t('trades.trades')} subtitle={t('trades.oneCardForAnother')} />

        <div className="trades__row">
          <Tabs tabs={tabs} active={tab} label={t('trades.tradeProposals')} />
          <div className="trades__box">{newButton}</div>
        </div>

        <div className="trades__column-3">
          <div className="trades__column-4">
            {isPaused ? (
              <Notice kind="error" icon="⏸️" withBar>{t('trades.tradesPausedForHours', { pauseHours: TRADE_RULES.pauseHours, withFriend: data.paused.withFriend, value: timeLeft(data.paused.endsOn, true) })}</Notice>
            ) : (
              tab === 'received' && (
                <Notice kind="info" withBar>{t('trades.aProposalExpiresAfter', { proposalHours: TRADE_RULES.proposalHours, pauseHours: TRADE_RULES.pauseHours })}</Notice>
              )
            )}

            {loading && <Skeleton className="trades__skeleton" />}
            {error && <ErrorMessage />}
            {data && itemList.length === 0 && <p>{t(emptyText[tab])}</p>}

            {itemList.length > 0 && (
              <ul className="trades__list">
                {itemList.map((proposal) => (
                  <li key={proposal.id}>
                    {tab === 'received' && (
                      <ReceivedProposal proposal={proposal} isPaused={isPaused} onDecline={() => decline(proposal.id)} />
                    )}
                    {tab === 'sent' && <SentProposal proposal={proposal} onCancel={() => setToCancel(proposal)} />}
                    {tab === 'history' && <PastProposal proposal={proposal} />}
                  </li>
                ))}
              </ul>
            )}

            <div className="trades__box-2">{newButton}</div>
          </div>

          {/* Desktop: the rules on the right */}
          <aside className="trades__aside">
            <h2 className="trades__heading">{t('trades.howTradesWork')}</h2>
            <ul className="trades__list-2">
              <li>{t('trades.youTradeCardsOnly')}</li>
              <li>{t('trades.1CardFor1')}</li>
              <li>{t('trades.aProposalLastsHours', { proposalHours: TRADE_RULES.proposalHours })}</li>
              <li>{t('trades.afterAnAcceptedTrade', { pauseHours: TRADE_RULES.pauseHours })}</li>
              <li>{t('trades.theEchoMarketUnlocks', { matchesToUnlock: TRADE_RULES.matchesToUnlock })}</li>
            </ul>
          </aside>
        </div>
      </div>

      {toCancel && (
        <Modal title={t('trades.cancelTheProposal')} onClose={closeCancel}>
          <p className="trades__text">{t('trades.theProposalToWill', { name: toCancel.friend.name, name2: toCancel.offered.name })}</p>
          <Button variant="destructive" onClick={cancel}>{t('trades.cancelProposal')}</Button>
          <Button variant="secondary" onClick={closeCancel}>{t('trades.keepTheProposal')}</Button>
        </Modal>
      )}
    </AppLayout>
  )
}

const emptyText = {
  received: 'trades.emptyReceived',
  sent: 'trades.emptySent',
  history: 'trades.emptyHistory',
}

const panel = 'trades__panel'

/**
 * Proposal you received: "Ti offre" (offers you) ⇄ "Vuole" (wants)
 *
 * @param {object} props - the component props
 * @param {object} props.proposal
 * @param {boolean} props.isPaused - true while the 48-hour pause is active
 * @param {Function} props.onDecline
 * @returns {JSX.Element}
 */
function ReceivedProposal({ proposal, isPaused, onDecline }) {
  const { t } = useLanguage()
  const navigate = useNavigate()
  return (
    <article className={panel}>
      <div className="trades__received-proposal-row">
        <h3 className="trades__received-proposal-subheading">{proposal.friend.name}</h3>
        <p className="trades__received-proposal-caption">{t('trades.expiresIn', { value: timeLeft(proposal.expiresOn) })}</p>
      </div>
      <CardPair
        left={{ label: t('trades.offersYou'), card: proposal.offered }}
        right={{ label: t('trades.wants'), card: proposal.request }}
        showName={false}
      />
      <div className="trades__received-proposal-row-2">
        <Button onClick={() => navigate(`/trades/${proposal.id}`)} disabled={isPaused} className="trades__received-proposal-button">{t('trades.accept')}</Button>
        <Button variant="secondary" onClick={onDecline} className="trades__received-proposal-button-2">{t('trades.decline')}</Button>
      </div>
    </article>
  )
}

/**
 * Proposal you sent: "Offri" (you offer) ⇄ "Chiedi" (you ask)
 *
 * @param {object} props - the component props
 * @param {object} props.proposal
 * @param {Function} props.onCancel
 * @returns {JSX.Element}
 */
function SentProposal({ proposal, onCancel }) {
  const { t } = useLanguage()
  return (
    <article className="trades__sent-proposal">
      <div className="trades__sent-proposal-row">
        <h3 className="trades__sent-proposal-subheading">A {proposal.friend.name}</h3>
        <p className="trades__sent-proposal-caption">{t('trades.waitingExpiresIn', { value: timeLeft(proposal.expiresOn) })}</p>
      </div>
      <div className={panel}>
        <CardPair left={{ label: t('trades.youOffer'), card: proposal.offered }} right={{ label: t('trades.youAsk'), card: proposal.request }} />
      </div>
      <Button variant="destructive" onClick={onCancel}>{t('trades.cancelProposal')}</Button>
    </article>
  )
}

/**
 * A proposal already finished, in the trade history.
 *
 * @param {object} props - the component props
 * @param {object} props.proposal
 * @returns {JSX.Element}
 */
function PastProposal({ proposal }) {
  const { t } = useLanguage()
  return (
    <article className={panel}>
      <div className="trades__past-proposal-row">
        <h3 className="trades__past-proposal-subheading">{proposal.friend.name}</h3>
        <p className={`trades__past-proposal-caption ${proposal.status === 'accepted' ? 'trades__past-proposal-caption--accepted' : 'trades__past-proposal-caption--not-accepted'}`}>
          {statusLabels[proposal.status] ? t(statusLabels[proposal.status]) : proposal.status}
        </p>
      </div>
      <CardPair left={{ label: t('trades.offered'), card: proposal.offered }} right={{ label: t('trades.requested'), card: proposal.request }} />
    </article>
  )
}

/**
 * The market unlocks after N matches
 *
 * @param {object} props - the component props
 * @param {number} props.matches - matches played
 * @param {number} props.requests - matches required
 * @returns {JSX.Element}
 */
function MarketLocked({ matches, requests }) {
  const { t } = useLanguage()
  const notches = Array.from({ length: requests }, (_, i) => i)
  return (
    <>
      <section className="trades__market-locked">
        <span aria-hidden="true" className="trades__market-locked-label">🔒</span>
        <h2 className="trades__market-locked-heading">{t('trades.theEchoMarketUnlocks2', { requests })}</h2>
        <div className="trades__market-locked-row" aria-hidden="true">
          {notches.map((i) => (
            <span key={i} className={`trades__market-locked-label-2 ${i < matches ? 'trades__market-locked-label-2--on' : 'trades__market-locked-label-2--off'}`} />
          ))}
        </div>
        <p className="trades__market-locked-text">
          {t('trades.ofMatchesPlayedLeft', { matches, requests, value: requests - matches })}</p>
      </section>
      <LinkButton to="/play">{t('trades.playAMatch')}</LinkButton>
    </>
  )
}
