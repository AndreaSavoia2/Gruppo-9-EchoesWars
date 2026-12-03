import { useEffect, useState } from 'react'
import { Link } from 'react-router'
import AppLayout from '../components/AppLayout'
import PageHeader from '../components/PageHeader'
import Notice from '../components/Notice'
import Button, { LinkButton } from '../components/Button'
import SelectableRow from '../components/SelectableRow'
import Skeleton from '../components/Skeleton'
import ErrorMessage from '../components/ErrorMessage'
import CardPair from '../components/trades/CardPair'
import SelectableCard from '../components/trades/SelectableCard'
import { getCardsToAsk, getMyTradeCards, sendProposal } from '../api/trades'
import { searchUsers } from '../api/friends'
import { useLanguage } from '../i18n/LanguageContext'
import { TRADE_RULES } from '../data/rules'
import './NewProposal.scss'

/**
 * /trades/new — a single page, 5 moments:
 *   1 friend → 2 your card → 3 the card you want → 4 summary → 5 sent
 *
 * @returns {JSX.Element}
 */
export default function NewProposal() {
  const { t } = useLanguage()
  const [step, setStep] = useState(1)
  const [friend, setFriend] = useState(null)
  const [myCard, setMyCard] = useState(null)
  const [theirCard, setTheirCard] = useState(null)
  const [sending, setSending] = useState({ inProgress: false, error: null })

  /** Sends the trade proposal. */
  async function send() {
    setSending({ inProgress: true, error: null })
    try {
      await sendProposal({ friendId: friend.id, offeredCardId: myCard.id, requestedCardId: theirCard.id })
      setStep(5)
    } catch (err) {
      // err.userText = the reason prepared by trades.js (e.g. the friend does not have the card)
      setSending({ inProgress: false, error: err.userText ?? t('newProposal.sendFailed') })
    }
  }

  // Texts of every step: title, subtitle, "‹ back"
  const texts = {
    1: [t('trades.newProposal'), t('trades.oneCardForAnother'), t('trades.trades')],
    2: [t('trades.newProposal'), t('newProposal.with', { name: friend?.name }), t('newProposal.friend')],
    3: [t('trades.newProposal'), t('newProposal.fromCollection', { name: friend?.name }), t('newProposal.yourCard')],
    4: [t('newProposal.summary'), t('newProposal.checkBefore'), t('newProposal.requestedCard')],
    5: [t('newProposal.proposalSent'), null, null],
  }
  const [title, subtitle, back] = texts[step]

  return (
    <AppLayout activePage="trades">
      <div className="new-proposal__column">
        <PageHeader title={title} subtitle={subtitle} />

        {back &&
          (step === 1 ? (
            <Link to="/trades" className="new-proposal__link">
              ‹ {back}
            </Link>
          ) : (
            <button type="button" onClick={() => setStep(step - 1)} className="new-proposal__button">
              ‹ {back}
            </button>
          ))}

        {step <= 3 && <Progress step={step} />}

        {step === 1 && (
          <FriendStep
            selected={friend}
            onChoose={(picked) => {
              // Change friend → the chosen cards are no longer valid
              if (picked.id !== friend?.id) setTheirCard(null)
              setFriend(picked)
            }}
            onNext={() => setStep(2)}
          />
        )}
        {step === 2 && (
          <MyCardStep
            choice={myCard}
            onChoose={(card) => {
              if (card.rarity !== myCard?.rarity) setTheirCard(null)
              setMyCard(card)
            }}
            onNext={() => setStep(3)}
          />
        )}
        {step === 3 && <TheirCardStep friend={friend} rarity={myCard.rarity} choice={theirCard} onChoose={setTheirCard} onNext={() => setStep(4)} />}

        {step === 4 && (
          <>
            <div className="new-proposal__box">
              <CardPair
                left={{ label: t('newProposal.youOffer'), card: myCard }}
                right={{ label: t('newProposal.ask', { name: friend.name }), card: theirCard }}
              />
            </div>
            <ul className="new-proposal__list">
              <li>{t('newProposal.theProposalLastsHours', { proposalHours: TRADE_RULES.proposalHours, name: friend.name })}</li>
              <li>{t('newProposal.staysReservedUntilThe', { name: myCard.name })}</li>
              <li>{t('newProposal.theTradeHappensOnly', { name: friend.name })}</li>
            </ul>
            <Button onClick={send} disabled={sending.inProgress} className="new-proposal__button-2">
              {sending.inProgress ? t('newProposal.sending') : t('newProposal.sendProposal')}
            </Button>
            {sending.error && <ErrorMessage text={sending.error} />}
          </>
        )}

        {step === 5 && (
          <>
            <div className="new-proposal__column-2">
              <Notice kind="success" withBar>{t('newProposal.proposalSentToWe', { name: friend.name })}</Notice>
              <div className="new-proposal__box-2">
                <CardPair left={{ label: t('newProposal.youOffer'), card: myCard }} right={{ label: t('newProposal.youAsk'), card: theirCard }} />
              </div>
              <p className="new-proposal__text">{t('newProposal.itExpiresInHours', { proposalHours: TRADE_RULES.proposalHours, name: friend.name })}</p>
            </div>
            <div className="new-proposal__column-3">
              <LinkButton to="/trades?tab=sent" className="new-proposal__button-3">{t('newProposal.seeSentProposals')}</LinkButton>
              <LinkButton to="/trades" variant="secondary" className="new-proposal__button-4">{t('newProposal.backToTrades')}</LinkButton>
            </div>
          </>
        )}
      </div>
    </AppLayout>
  )
}

/**
 * "Passo 2 di 3 · ..." (step 2 of 3) + bar in 3 pieces
 *
 * @param {object} props - the component props
 * @param {number} props.step
 * @returns {JSX.Element}
 */
function Progress({ step }) {
  const { t } = useLanguage()
  const names = [t('newProposal.stepFriend'), t('newProposal.stepOffer'), t('newProposal.stepAsk')]
  return (
    <div className="new-proposal__progress">
      <p className="new-proposal__progress-text">{t('newProposal.stepOf3', { step, value: names[step - 1] })}
      </p>
      <div className="new-proposal__progress-row" aria-hidden="true">
        {[1, 2, 3].map((n) => (
          <span key={n} className={`new-proposal__progress-label ${n <= step ? 'new-proposal__progress-label--on' : 'new-proposal__progress-label--off'}`} />
        ))}
      </div>
    </div>
  )
}

/**
 * Step 1 of the trade proposal: choose the friend.
 * The backend has no friend list yet: you search the friend by username.
 *
 * @param {object} props - the component props
 * @param {object|null} props.selected
 * @param {Function} props.onChoose
 * @param {Function} props.onNext
 * @returns {JSX.Element}
 */
function FriendStep({ selected, onChoose, onNext }) {
  const { t } = useLanguage()
  const [text, setText] = useState('')
  const [users, setUsers] = useState(null)
  const [error, setError] = useState(null)

  /** Searches the users whose name contains the text */
  async function search(value) {
    try {
      setUsers(await searchUsers(value))
      setError(null)
    } catch (err) {
      setError(err)
    }
  }

  // [text] = again every time the text changes, but only after a short pause (400 ms)
  useEffect(() => {
    const value = text.trim().replace(/^@/, '')
    if (value.length < 2) {
      setUsers(null)
      return
    }
    const timer = setTimeout(() => search(value), 400)
    return () => clearTimeout(timer)
  }, [text])

  return (
    <>
      <label htmlFor="trade-friend" className="new-proposal__friend-step">{t('newProposal.yourFriendSUsername')}</label>
      <input
        id="trade-friend"
        type="text"
        value={text}
        onChange={(event) => setText(event.target.value)}
        placeholder={t('newProposal.eGKael')}
        autoComplete="off"
        className="new-proposal__friend-step-input"
      />
      {error && <ErrorMessage />}
      {users?.length === 0 && <p>{t('newProposal.noPlayerWithThis')}</p>}
      <ul className="new-proposal__friend-step-list">
        {users?.map((friend) => (
          <li key={friend.id}>
            <SelectableRow
              title={friend.name}
              detail={t('newProposal.youCanTradeOnly')}
              selected={friend.id === selected?.id}
              onChoose={() => onChoose(friend)}
            />
          </li>
        ))}
      </ul>
      <Button onClick={onNext} disabled={!selected} className="new-proposal__friend-step-button">{t('newProposal.next')}</Button>
    </>
  )
}

/**
 * Grid of selectable cards (only one can be chosen).
 *
 * @param {object} props - the component props
 * @param {object[]} props.cardList
 * @param {object|null} props.choice
 * @param {Function} props.onChoose
 * @returns {JSX.Element}
 */
function CardGrid({ cardList, choice, onChoose }) {
  return (
    <ul className="new-proposal__card-grid">
      {cardList.map((card) => (
        <li key={card.id}>
          <SelectableCard card={card} choice={card.id === choice?.id} onChoose={() => onChoose(card)} />
        </li>
      ))}
    </ul>
  )
}

/**
 * Step 2 of the trade proposal: choose your card to offer.
 *
 * @param {object} props - the component props
 * @param {object|null} props.choice
 * @param {Function} props.onChoose
 * @param {Function} props.onNext
 * @returns {JSX.Element}
 */
function MyCardStep({ choice, onChoose, onNext }) {
  const { t } = useLanguage()
  const [cardList, setCardList] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)

  /** Downloads your cards that you can offer */
  async function load() {
    try {
      setCardList(await getMyTradeCards())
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

  return (
    <>
      {loading && <Skeleton className="new-proposal__my-card-step" />}
      {error && <ErrorMessage />}
      {cardList && <CardGrid cardList={cardList} choice={choice} onChoose={onChoose} />}
      <Button onClick={onNext} disabled={!choice} className="new-proposal__my-card-step-button">{t('newProposal.next')}</Button>
    </>
  )
}

/**
 * Step 3 of the trade proposal: choose the card you ask the friend for (same rarity).
 *
 * @param {object} props - the component props
 * @param {object} props.friend
 * @param {string} props.rarity
 * @param {object|null} props.choice
 * @param {Function} props.onChoose
 * @param {Function} props.onNext
 * @returns {JSX.Element}
 */
function TheirCardStep({ friend, rarity, choice, onChoose, onNext }) {
  const { t, label } = useLanguage()
  const [cardList, setCardList] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)

  /** Downloads the cards of the game with the same rarity (the friend must own the chosen one) */
  async function load() {
    try {
      setCardList(await getCardsToAsk(rarity))
      setError(null)
    } catch (err) {
      setError(err)
    } finally {
      setLoading(false)
    }
  }

  // again if the rarity changes
  useEffect(() => {
    load()
  }, [rarity])

  return (
    <>
      {loading && <Skeleton className="new-proposal__their-card-step" />}
      {error && <ErrorMessage />}
      <p className="new-proposal__their-card-step-caption">{t('newProposal.chooseTheCardYou', { name: friend.name })}</p>
      {cardList?.length === 0 && (
        <p className="new-proposal__their-card-step-text">
          {t('newProposal.hasNoCardsTo', { name: friend.name, value: label(rarity).toLowerCase() })}</p>
      )}
      {cardList?.length > 0 && <CardGrid cardList={cardList} choice={choice} onChoose={onChoose} />}
      <Button onClick={onNext} disabled={!choice} className="new-proposal__their-card-step-button">{t('newProposal.reviewTheProposal')}</Button>
    </>
  )
}
