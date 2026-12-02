import { useEffect, useState } from 'react'
import { useNavigate, useParams } from 'react-router'
import AppLayout from '../components/AppLayout'
import Matchup from '../components/match/Matchup'
import Button, { LinkButton } from '../components/Button'
import Skeleton from '../components/Skeleton'
import ErrorMessage from '../components/ErrorMessage'
import { cancelChallenge, getChallenge } from '../api/challenges'
import { useLanguage } from '../i18n/LanguageContext'
import { initials } from '../utils/text'
import './ChallengeWaiting.scss'

const WAIT_MS = 2000 // how often to ask whether the friend has answered
const COUNTDOWN = 3 // seconds before starting the match

/**
 * /challenge/:id — waits for the friend's answer
 *
 * @returns {JSX.Element}
 */
export default function ChallengeWaiting() {
  const { t } = useLanguage()
  const { id } = useParams()
  const navigate = useNavigate()
  const [challenge, setChallenge] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)

  /** Downloads the challenge status */
  async function load() {
    try {
      setChallenge(await getChallenge(id))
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
  const [cancelling, setCancelling] = useState(false)

  const pending = challenge?.status === 'pending'
  const accepted = challenge?.status === 'accepted'

  // While it is pending, ask every 2 seconds whether the friend has answered
  useEffect(() => {
    if (!pending) return
    const timer = setTimeout(load, WAIT_MS)
    return () => clearTimeout(timer) // stops the timer if the page closes
  }, [challenge, pending])

  /** Cancels the challenge and goes back to the friend list. */
  async function cancel() {
    setCancelling(true)
    try {
      await cancelChallenge(id)
      navigate('/play/friend')
    } catch {
      setCancelling(false)
    }
  }

  return (
    <AppLayout activePage="play" mobileBackground="/images/play-background.png" hideMobileMenu>
      {loading && <Skeleton className="challenge-waiting__skeleton" />}
      {error && <ErrorMessage text={t('challengeWaiting.cannotLoadTheChallenge')} />}

      {pending && (
        <div className="challenge-waiting__column" aria-live="polite">
          <div className="challenge-waiting__column-2">
            <h1 className="challenge-waiting__title">{t('challengeWaiting.requestSent')}</h1>
            <p>{t('challengeWaiting.waitingForSAnswer', { name: challenge.friend.name })}</p>
            {/* The backend may not give an expiry: then we do not show the countdown */}
            {challenge.expiresOn && (
              <p className="challenge-waiting__caption">{t('challengeWaiting.theRequestExpiresIn')}{' '}<SecondsLeft expiresOn={challenge.expiresOn} />{t('challengeWaiting.seconds')}</p>
            )}
          </div>

          <div className="challenge-waiting__box">
            <Matchup opponentInitials={initials(challenge.friend.name)} />
          </div>

          <Button variant="secondary" onClick={cancel} disabled={cancelling} className="challenge-waiting__button">{t('challengeWaiting.cancelRequest')}</Button>
        </div>
      )}

      {accepted && <ChallengeAccepted challenge={challenge} />}

      {/* Declined or expired */}
      {challenge && !pending && !accepted && <ChallengeEnded challenge={challenge} />}
    </AppLayout>
  )
}

/**
 * Shows the seconds left before the expiry and updates itself every second
 *
 * @param {object} props - the component props
 * @param {string} props.expiresOn - ISO date of the expiry
 * @returns {JSX.Element}
 */
function SecondsLeft({ expiresOn }) {
  const [seconds, setSeconds] = useState(() => secondsTo(expiresOn))

  useEffect(() => {
    const timer = setInterval(() => setSeconds(secondsTo(expiresOn)), 1000)
    return () => clearInterval(timer)
  }, [expiresOn])

  return seconds
}

/**
 * How many seconds are left until a certain date (never below zero)
 *
 * @param {string} isoDate
 * @returns {number}
 */
function secondsTo(isoDate) {
  return Math.max(0, Math.ceil((new Date(isoDate) - Date.now()) / 1000))
}

/**
 * "@friend ha accettato!" + countdown, then the match starts
 *
 * @param {object} props - the component props
 * @param {object} props.challenge
 * @returns {JSX.Element}
 */
function ChallengeAccepted({ challenge }) {
  const { t } = useLanguage()
  const navigate = useNavigate()
  const [seconds, setSeconds] = useState(COUNTDOWN)

  useEffect(() => {
    if (seconds === 0) {
      navigate(`/match/${challenge.matchId}`, { state: { isNew: true } })
      return
    }
    const timer = setTimeout(() => setSeconds(seconds - 1), 1000)
    return () => clearTimeout(timer)
  }, [seconds, navigate, challenge.matchId])

  return (
    <div className="challenge-waiting__challenge-accepted" aria-live="polite">
      <div className="challenge-waiting__challenge-accepted-box">
        <h1 className="challenge-waiting__challenge-accepted-title">{t('challengeWaiting.accepted', { name: challenge.friend.name })}</h1>
        <p className="challenge-waiting__challenge-accepted-text">{t('challengeWaiting.theSimulationStartsIn', { seconds })}</p>
      </div>

      <div className="challenge-waiting__challenge-accepted-box-2">
        <Matchup opponentInitials={initials(challenge.friend.name)} middle={t('challengeWaiting.vs')} withWaves={false} opponentFaded={false} />
      </div>

      <div className="challenge-waiting__challenge-accepted-column">
        <p className="challenge-waiting__challenge-accepted-text-2">{t('challengeWaiting.theSimulationStartsIn', { seconds })}</p>
      </div>
    </div>
  )
}

/**
 * 2i "Sfida rifiutata" (challenge declined) · 2j "Nessuna risposta" (no answer)
 *
 * @param {object} props - the component props
 * @param {object} props.challenge
 * @returns {JSX.Element}
 */
function ChallengeEnded({ challenge }) {
  const { t } = useLanguage()
  const navigate = useNavigate()
  const declined = challenge.status === 'declined'

  /** Sends a new challenge to the same friend: back to the deck choice. */
  const sendAgain = () => navigate(`/play/friend/${challenge.friend.id}?name=${encodeURIComponent(challenge.friend.name)}`)

  return (
    <div className="challenge-waiting__challenge-ended" aria-live="polite">
      <div className="challenge-waiting__challenge-ended-column">
        <h1 className="challenge-waiting__challenge-ended-title">{declined ? t('challengeWaiting.challengeDeclined') : t('challengeWaiting.noAnswer')}</h1>
        <p>
          {declined
            ? t('challengeWaiting.cannotPlayNowTry', { name: challenge.friend.name })
            : t('challengeWaiting.didNotAnswerIn', { name: challenge.friend.name })}
        </p>
      </div>
      <span
        aria-hidden="true"
        className={`challenge-waiting__challenge-ended-label ${
          declined ? 'challenge-waiting__challenge-ended-label--declined' : 'challenge-waiting__challenge-ended-label--not-declined'
        }`}
      >
        {declined ? '✕' : '⏱'}
      </span>
      <div className="challenge-waiting__challenge-ended-column-2">
        {declined ? (
          <LinkButton to="/play/friend" className="challenge-waiting__challenge-ended-button">{t('challengeWaiting.challengeAnotherFriend')}</LinkButton>
        ) : (
          <Button onClick={sendAgain} className="challenge-waiting__challenge-ended-button-2">{t('challengeWaiting.sendAgain')}</Button>
        )}
        <LinkButton to="/" variant="secondary" className="challenge-waiting__challenge-ended-button-3">{t('challengeWaiting.backToHome')}</LinkButton>
      </div>
    </div>
  )
}
