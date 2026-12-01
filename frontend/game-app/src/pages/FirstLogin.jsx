import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router'
import Button from '../components/Button'
import Skeleton from '../components/Skeleton'
import ErrorMessage from '../components/ErrorMessage'
import Notice from '../components/Notice'
import CardImage from '../components/card/CardImage'
import { useUser } from '../context/UserContext'
import { chooseStarterDeck, getStarterDecks } from '../api/starterDecks'
import { DECK_RULES } from '../data/rules'
import './FirstLogin.scss'

// The 3 welcome steps (Figma O1-O3).
// "fit": cover = the image fills everything (cutting the edges),
//        contain = the whole image is visible (the pack).
const STEPS = [
  {
    image: '/images/desktop-background.png',
    fit: 'first-login__image--cover',
    title: 'Benvenuto, Risonante',
    text: 'Echoes’ War è un gioco di carte collezionabili digitale. Collezioni combattenti, prepari i mazzi e sfidi altri giocatori.',
  },
  {
    image: '/images/deck-background.png',
    fit: 'first-login__image--cover',
    title: 'Prepara il tuo mazzo',
    text: `Scegli ${DECK_RULES.echoes} Echi e ${DECK_RULES.cards} carte, con un costo massimo di ${DECK_RULES.points} punti. In battaglia non devi scegliere le mosse: la sfida è automatica.`,
  },
  {
    image: '/images/pack.png',
    fit: 'first-login__image--contain',
    title: 'Gioca e guadagna crediti',
    text: 'Ogni partita ti dà crediti: 10 per una vittoria, 5 per un pareggio, 2 per una sconfitta. Con 100 crediti apri una busta da 5 carte.',
  },
]

/**
 * /welcome → first login screens. A single page that changes "step".
 * You get here by yourself at the first login (see AppGuard: user.firstLogin = true = no decks yet).
 * After the 3 steps (or "Salta") the user chooses the starter deck: without a deck you cannot play.
 *
 * @returns {JSX.Element}
 */
export default function FirstLogin() {
  const [step, setStep] = useState(0) // 0, 1, 2 = the steps · 3 = choice of the starter deck
  const last = step === STEPS.length - 1

  // "Salta" (skip) or "Scegli il tuo mazzo": to the choice of the starter deck
  const finish = () => setStep(STEPS.length)

  if (step === STEPS.length) return <ChooseStarter />

  const { image, fit, title, text } = STEPS[step]

  return (
    // Mobile: image above + panel below. Desktop: image on the left + panel on the right.
    <main className="first-login__main">
      {/* key={step}: when the step changes the image is "reborn" and plays the appear animation again */}
      <div className="first-login__box">
        <img key={step} src={image} alt="" className={`first-login__image ${fit}`} />
      </div>

      {/* -mt-6 + rounded corners: the panel "rises" a bit over the image (mobile only) */}
      <section
        aria-labelledby="welcome-title"
        className="first-login__section"
      >
        {/* Progress dots: the active one is wider and darker */}
        <div className="first-login__row">
          {STEPS.map((_, i) => (
            <span
              key={i}
              aria-hidden="true"
              className={`first-login__label ${i === step ? 'first-login__label--on' : 'first-login__label--off'}`}
            />
          ))}
          <p className="first-login__caption">
            Passo {step + 1} di {STEPS.length}
          </p>
        </div>

        <h1 id="welcome-title" className="first-login__title">
          {title}
        </h1>
        <p className="first-login__text">{text}</p>

        <div className="first-login__column">
          {last ? (
            <Button onClick={finish}>Scegli il tuo mazzo</Button>
          ) : (
            <>
              <Button onClick={() => setStep(step + 1)}>Avanti</Button>
              <button onClick={finish} className="first-login__button">
                Salta
              </button>
            </>
          )}
        </div>
      </section>
    </main>
  )
}

/**
 * Last welcome step: the choice of one of the 3 starter decks.
 * ✅ CONNECTED: GET /private/starter-decks + POST /private/starter-decks/{code}/select
 *
 * @returns {JSX.Element}
 */
function ChooseStarter() {
  const navigate = useNavigate()
  const { markWelcomeSeen, reload } = useUser()
  const [decks, setDecks] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const [chosen, setChosen] = useState(null) // code of the chosen deck
  const [sending, setSending] = useState({ inProgress: false, error: null })

  /** Downloads the 3 starter decks */
  async function load() {
    try {
      setDecks(await getStarterDecks())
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

  /** Sends the choice; then the user data is reloaded (now they have a deck) and we go to the home */
  async function confirm() {
    setSending({ inProgress: true, error: null })
    try {
      await chooseStarterDeck(chosen)
      markWelcomeSeen()
      reload()
      navigate('/', { replace: true })
    } catch {
      setSending({ inProgress: false, error: 'Non è stato possibile scegliere il mazzo. Riprova.' })
    }
  }

  return (
    <main className="first-login__choose-starter">
      <div className="first-login__choose-starter-column">
        <h1 className="first-login__choose-starter-title">Scegli il tuo primo mazzo</h1>
        <p>
          Ogni mazzo ha {DECK_RULES.cards} carte di 2 Echi ed è pronto per giocare. Potrai creare altri mazzi con le carte delle
          buste.
        </p>
      </div>

      {loading && <Skeleton className="first-login__choose-starter-skeleton" />}
      {error && <ErrorMessage text="Impossibile caricare i mazzi. Riprova più tardi." />}

      {decks && (
        <ul className="first-login__choose-starter-list">
          {decks.map((deck) => (
            <li key={deck.code}>
              <button
                type="button"
                onClick={() => setChosen(deck.code)}
                aria-pressed={chosen === deck.code}
                className={`first-login__choose-starter-button ${
                  chosen === deck.code ? 'first-login__choose-starter-button--chosen' : 'first-login__choose-starter-button--not-chosen'
                }`}
              >
                <span className="first-login__choose-starter-title-2">{deck.name}</span>
                <span className="first-login__choose-starter-label">
                  {deck.echoes.join(' + ')} · {deck.points} punti
                </span>
                {/* Preview: the 3 strongest cards of the deck */}
                <span className="first-login__choose-starter-label-2">
                  {deck.cards.slice(0, 3).map((card) => (
                    <CardImage key={card.id} card={card} className="first-login__choose-starter-card-image" />
                  ))}
                </span>
              </button>
            </li>
          ))}
        </ul>
      )}

      {sending.error && <Notice kind="error">{sending.error}</Notice>}
      {decks && (
        <Button className="first-login__choose-starter-button-2" onClick={confirm} disabled={!chosen || sending.inProgress}>
          Inizia a giocare
        </Button>
      )}
    </main>
  )
}
