import { useEffect, useState } from 'react'
import { Link } from 'react-router'
import AppLayout from './AppLayout'
import PageHeader from './PageHeader'
import MatchDeck from './MatchDeck'
import Button from './Button'
import Panel from './Panel'
import Skeleton from './Skeleton'
import ErrorMessage from './ErrorMessage'
import { useLanguage } from '../i18n/LanguageContext'
import { getDecks } from '../api/decks'
import './DeckPicker.scss'

/**
 * "Scegli il mazzo" (choose the deck) screen: used both by the random match and by the friend challenge.
 * subtitle:    text under the title (desktop only)
 * back:        { path, text, mobileText } for the "‹ ..." link at the top
 * mobileNotice: text of the purple box under the title (mobile only, optional)
 * buttonText:  e.g. "Inizia la partita"
 * onConfirm:   function called with the chosen deck when the button is pressed
 *
 * @param {object} props - the component props
 * @param {string} props.subtitle
 * @param {{ path: string, text: string, mobileText?: string }} props.back
 * @param {string} [props.mobileNotice]
 * @param {string} props.buttonText
 * @param {Function} props.onConfirm
 * @returns {JSX.Element}
 */
export default function DeckPicker({ subtitle, back, mobileNotice, buttonText, onConfirm }) {
  const { t, label } = useLanguage()
  const [data, setData] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)

  /** Downloads the decks of the player */
  async function load() {
    try {
      setData(await getDecks())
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
  const decks = data?.decks
  const [chosenId, setChosenId] = useState(null)
  const [sending, setSending] = useState({ inProgress: false, error: null })

  const chosenDeck = decks?.find((m) => m.id === chosenId)

  /** Calls onConfirm with the chosen deck. */
  async function confirm() {
    setSending({ inProgress: true, error: null })
    try {
      await onConfirm(chosenDeck)
    } catch (err) {
      // err.userText = a precise message prepared by the api file (e.g. "Puoi sfidare solo i tuoi amici")
      setSending({ inProgress: false, error: err.userText ?? t('deckPicker.somethingWentWrong') })
    }
  }

  const legend = (
    <p className="deck-picker">{t('deckPicker.deckNotValidFix')}</p>
  )

  return (
    <AppLayout activePage="play" mobileBackground="/images/deck-background.png" desktopBackground="/images/deck-background-desktop.png" hideMobileMenu>
      <div className="deck-picker__column">
        {/* Mobile: "‹ Indietro" (back) above the title */}
        <Link to={back.path} className="deck-picker__link">
          ‹ {back.mobileText ?? t('deckPicker.back')}
        </Link>

        <PageHeader title={t('deckPicker.chooseTheDeck')}>
          <p className="deck-picker__text">{subtitle}</p>
          <Link to={back.path} className="deck-picker__link-2">
            ‹ {back.text}
          </Link>
        </PageHeader>

        {mobileNotice && (
          <p className="deck-picker__caption">
            <span aria-hidden="true" className="deck-picker__label">✓</span>
            {mobileNotice}
          </p>
        )}

        <div className="deck-picker__row">
          {/* List of decks: inside a panel on desktop */}
          <section className="deck-picker__section">
            <h2 className="deck-picker__heading">{t('deckPicker.yourDecks')}</h2>
            {legend}

            {loading && (
              <div className="deck-picker__grid">
                {[1, 2, 3, 4, 5, 6].map((n) => (
                  <Skeleton key={n} className="deck-picker__skeleton" />
                ))}
              </div>
            )}
            {error && <ErrorMessage />}
            {decks?.length === 0 && <p>{t('deckPicker.youHaveNoDecks')}</p>}

            {decks?.length > 0 && (
              <div className="deck-picker__grid-2">
                {decks.map((deck) => (
                  <MatchDeck
                    key={deck.id}
                    deck={deck}
                    chosenOne={deck.id === chosenId}
                    onChoose={() => setChosenId(deck.id)}
                  />
                ))}
              </div>
            )}
          </section>

          {/* Desktop: summary on the right */}
          <div className="deck-picker__box">
            <Panel title={t('deckPicker.chosenDeck')}>
              {chosenDeck ? (
                <>
                  <p className="deck-picker__text-2">{chosenDeck.name}</p>
                  <p>
                    {t('deckPicker.summary', { cards: chosenDeck.cardCount, maxCards: chosenDeck.maxCards, points: chosenDeck.points, maxPoints: chosenDeck.maxPoints })}
                    {chosenDeck.schools?.length > 0 && ` · ${chosenDeck.schools.map(label).join(' + ')}`}
                  </p>
                </>
              ) : (
                <p>{t('deckPicker.noDeckChosen')}</p>
              )}
              <Button className="deck-picker__button" onClick={confirm} disabled={!chosenDeck || sending.inProgress}>
                {sending.inProgress ? t('deckPicker.pleaseWait') : buttonText}
              </Button>
              {sending.error && <ErrorMessage text={sending.error} />}
            </Panel>
          </div>
        </div>
      </div>

      {/* Mobile: fixed bar at the bottom with the button */}
      <div className="deck-picker__column-2">
        <p className="deck-picker__text-3">
          {chosenDeck ? t('deckPicker.chosen', { name: chosenDeck.name }) : t('deckPicker.chooseADeck')}
        </p>
        <Button onClick={confirm} disabled={!chosenDeck || sending.inProgress}>
          {sending.inProgress ? t('deckPicker.pleaseWait') : buttonText}
        </Button>
        {sending.error && <ErrorMessage text={sending.error} />}
      </div>
    </AppLayout>
  )
}
