import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router'
import Skeleton from '../components/Skeleton'
import ErrorMessage from '../components/ErrorMessage'
import PlayerSide from '../components/replay/PlayerSide'
import CardImage from '../components/card/CardImage'
import { useUser } from '../context/UserContext'
import { useLanguage } from '../i18n/LanguageContext'
import { getReplay } from '../api/matches'
import '../components/replay/battle.scss'
import './Replay.scss'

// Style of the Pause / x2 / Skip buttons (like the Exit button)
const CONTROL_CLASSES =
  'replay__control'

// How long every moment of the round lasts (in milliseconds)
const DURATION = { cards: 1500, clash: 1500, outcome: 2000 }

/**
 * Automatic full-screen battle. It is used in 2 places:
 *   /match/:id/battle → right after matchmaking (way="battle")
 *       end → "Hai vinto / Hai perso" screen   ·   Exit → Home
 *   /match/:id/replay → "Rivedi partita" from the details (way="replay")
 *       end → back to the details              ·   Exit → back to the details
 *
 * @param {object} props - the component props
 * @param {'battle'|'replay'} [props.way='replay']
 * @returns {JSX.Element}
 */
export default function Replay({ way = 'replay' }) {
  const { t } = useLanguage()
  const { id } = useParams()
  const navigate = useNavigate()
  const [replay, setReplay] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)

  /** Downloads the replay of the match */
  async function load() {
    try {
      setReplay(await getReplay(id))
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
  const { data: user } = useUser()

  // Where we are: which round (index) and which moment
  const [index, setIndex] = useState(0)
  const [moment, setMoment] = useState('cards') // 'cards' → 'clash' → 'outcome'
  // Controls: pause and speed (1 normal, 2 double)
  const [paused, setPaused] = useState(false)
  const [speed, setSpeed] = useState(1)

  const details = `/match/${id}/details`
  const end = way === 'battle' ? `/match/${id}` : details
  const exitTarget = way === 'battle' ? '/' : details
  const round = replay?.round[index]

  // Moves the replay forward by itself, one moment at a time
  useEffect(() => {
    if (!round || paused) return
    const timer = setTimeout(() => {
      if (moment === 'cards') setMoment('clash')
      else if (moment === 'clash') setMoment('outcome')
      else if (index < replay.round.length - 1) {
        setIndex(index + 1)
        setMoment('cards')
      } else {
        // finished! replace = the "back" key does not restart the battle
        navigate(end, { replace: true })
      }
    }, DURATION[moment] / speed)
    return () => clearTimeout(timer)
  }, [round, moment, index, replay, navigate, end, paused, speed])

  // Esc key = like the "Esci" (exit) button
  useEffect(() => {
    const onKey = (event) => event.key === 'Escape' && navigate(exitTarget, { replace: true })
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [navigate, exitTarget])

  // In the "outcome" moment we show the situation at the END of the round
  const status = moment === 'outcome' ? round?.after : round
  const inClash = moment === 'clash'

  // What to animate for every side ("you" or "opponent"):
  //   cards   → the card "enters" (flies from the deck) if in the previous round the place was empty
  //   outcome → the DEF drops from the one at the start of the round, the destroyed card flies to the discards,
  //             the heart pulses if the HP dropped
  const previous = index > 0 ? replay?.round[index - 1].after : null
  /**
   * The animations of one side in this moment of the round.
   * @param {'you'|'opponent'} who - which side
   * @returns {object} props to pass to <PlayerSide>
   */
  function animations(who) {
    if (!round) return {}
    if (moment === 'cards') return { entering: Boolean(round[who].card) && !previous?.[who].card }
    if (moment === 'outcome') {
      return {
        previousDef: round[who].card?.def,
        destroyed: !round.after[who].card && round[who].card ? round[who].card : null,
        previousHp: round[who].hp,
      }
    }
    return {}
  }

  return (
    // The frame cuts what goes out of the screen while the field shakes (no scrollbars)
    <div className="replay-frame">
      <main
        className={`replay ${
          inClash ? 'battle-shake' : ''
        } ${paused ? 'battle-paused' : ''}`}
        style={{ '--battle-speed': speed }}
      >
        {/* Darkened arena background */}
        <picture aria-hidden="true">
          <source media="(min-width: 1024px)" srcSet="/images/random-mode.png" />
          <img src="/images/play-background.png" alt="" className="replay__image" />
        </picture>
  
        {/* Button to exit: in battle it goes to the Home, in the replay to the details.
            The result stays in the History anyway. */}
        {/* replace = with the browser "back" key you do not go back into the battle */}
        <Link
          to={exitTarget}
          replace
          className="replay__link"
        >{t('replay.exit')}</Link>
  
        {/* Controls: Pause · Speed · Skip to the end */}
        {round && (
          <div className="replay__row">
            <button type="button" onClick={() => setPaused(!paused)} aria-pressed={paused} className={CONTROL_CLASSES}>
              {paused ? t('replay.resume') : t('replay.pause')}
            </button>
            <button
              type="button"
              onClick={() => setSpeed(speed === 1 ? 2 : 1)}
              aria-pressed={speed === 2}
              aria-label={speed === 1 ? t('replay.doubleSpeed') : t('replay.normalSpeed')}
              className={CONTROL_CLASSES}
            >
              {speed === 1 ? 'x2' : 'x1'}
            </button>
            <button type="button" onClick={() => navigate(end, { replace: true })} className={CONTROL_CLASSES}>{t('replay.skip')}</button>
          </div>
        )}
  
        {loading && <Skeleton className="replay__skeleton" />}
        {error && (
          <div className="replay__box">
            <ErrorMessage text={t('replay.cannotLoadTheReplay')} />
          </div>
        )}
  
        {status && (
          <>
            <div className="replay__box-2">
              <PlayerSide
                name={replay.opponent.name}
                status={status.opponent}
                atTop
                hideCard={inClash}
                speed={speed}
                {...animations('opponent')}
              />
            </div>
  
            {/* Middle: round number, clash or outcome message */}
            <div className="replay__row-2" aria-live="polite">
              {inClash ? (
                <Clash round={round} />
              ) : moment === 'outcome' && round.outcome ? (
                <div className="replay__box-3 battle-outcome">
                  <p className="replay__text">{round.outcome.title}</p>
                  <p className="replay__caption">{round.outcome.detail}</p>
                </div>
              ) : (
                <p
                  key={round.count}
                  className="replay__text-2 battle-pop">{t('replay.round', { count: round.count, roundMax: replay.roundMax })}
                </p>
              )}
            </div>
  
            <PlayerSide
              name={`Tu · ${user?.name ?? ''}`}
              status={status.you}
              hideCard={inClash}
              speed={speed}
              {...animations('you')}
            />
  
            <p className="replay__caption-2">{t('replay.theBattleIsAutomatic')}</p>
          </>
        )}
      </main>
    </div>
  )
}

/**
 * The two cards clash in the middle, with the damage taken
 *
 * @param {object} props - the component props
 * @param {object} props.round
 * @returns {JSX.Element}
 */
function Clash({ round }) {
  const { opponent, you } = round
  return (
    <div className="replay__clash">
      {/* Attack: the cards dash towards each other, then the impact: flash in the middle */}
      <div className="replay__clash-box battle-attack-down">
        <CardImage card={opponent.card} className="replay__clash-card-image" />
      </div>
      <div className="replay__clash-box-2 battle-attack-up">
        <CardImage card={you.card} className="replay__clash-card-image-2" />
      </div>
      <div className="battle-flash" aria-hidden="true" />
      {round.opponentDamage > 0 && <Damage value={round.opponentDamage} className="replay__clash-damage" />}
      {round.yourDamage > 0 && <Damage value={round.yourDamage} className="replay__clash-damage-2" />}
    </div>
  )
}

/**
 * Red number of the damage taken during the clash (e.g. −3).
 *
 * @param {object} props - the component props
 * @param {number} props.value
 * @param {string} props.className
 * @returns {JSX.Element}
 */
function Damage({ value, className }) {
  return (
    <span
      className={`replay__damage battle-damage ${className}`}
    >
      −{value}
    </span>
  )
}
