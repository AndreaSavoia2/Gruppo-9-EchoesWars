import { useEffect, useMemo, useState } from 'react'
import { Link, Navigate, useNavigate, useParams, useSearchParams } from 'react-router'
import AppLayout from '../components/AppLayout'
import Button from '../components/Button'
import Modal from '../components/Modal'
import Skeleton from '../components/Skeleton'
import ErrorMessage from '../components/ErrorMessage'
import CardFiltersModal from '../components/decks/CardFiltersModal'
import { NO_FILTERS, filterCards, countFilters } from '../components/decks/cardFilters'
import { deleteDeck, getAvailableCards, getDeck, saveDeck } from '../api/decks'
import { findEcho } from '../data/echoes'
import { DECK_RULES } from '../data/rules'
import CardImage from '../components/card/CardImage'
import { useLanguage } from '../i18n/LanguageContext'
import EnlargedCard from '../components/collection/EnlargedCard'
import './DeckEditor.scss'

/**
 * Deck editor:
 *   /collection/decks/new/cards?echo=Sapienza&echo=Oblio → new deck (step 2)
 *   /collection/decks/:id                                  → edits an existing deck
 *
 * @returns {JSX.Element}
 */
export default function DeckEditor() {
  const { t } = useLanguage()
  const { id } = useParams()
  const [params] = useSearchParams()

  const [deck, setDeck] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)

  /** Edit: first we download the saved deck (a new deck has no id: nothing to download) */
  async function load() {
    try {
      setDeck(await (id ? getDeck(id) : null))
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

  if (!id) {
    const echoes = params.getAll('echo')
    // Without 2 Echoes the deck cannot be built: back to step 1
    if (echoes.length !== DECK_RULES.echoes) return <Navigate to="/collection/decks/new" replace />
    return <Editor echoes={echoes} />
  }

  return loading || error ? (
    <AppLayout activePage="collection" mobileBackground="/images/deck-background.png" desktopBackground="/images/deck-background-desktop.png">
      {loading && <Skeleton className="deck-editor__skeleton" />}
      {error && <ErrorMessage text={t('deckEditor.cannotLoadTheDeck')} />}
    </AppLayout>
  ) : deck.starter ? (
    <StarterDeck deck={deck} />
  ) : (
    <Editor id={id} echoes={deck.echoes} initialName={deck.name} initialCards={deck.cardList} />
  )
}

/**
 * The starter deck (chosen at the first login): only to look at.
 * The backend does not allow to edit or delete it, so there are no buttons.
 *
 * @param {object} props - the component props
 * @param {{ name: string, echoes: string[], cardList: { cardId: number, copies: number, card: object }[] }} props.deck
 * @returns {JSX.Element}
 */
function StarterDeck({ deck }) {
  const { t, label } = useLanguage()
  const total = deck.cardList.reduce((sum, row) => sum + row.copies, 0)
  // The card opened in big (null = none). The starter cards are not in the collection,
  // so this is the only place where the player can look at them closely.
  const [enlarged, setEnlarged] = useState(null)
  return (
    <AppLayout activePage="collection" mobileBackground="/images/deck-background.png" desktopBackground="/images/deck-background-desktop.png">
      <div className="deck-editor__starter-deck-column">
        <Link to="/collection/decks" className="deck-editor__starter-deck-link">{t('deckEditor.decks')}</Link>
        <h1 className="deck-editor__starter-deck-title">{deck.name}</h1>
        <p>{t('deckEditor.starterDeckCardsIt', { value: deck.echoes.map(label).join(' + '), total })}</p>
        <ul className="deck-editor__starter-deck-list">
          {deck.cardList.map(({ cardId, copies, card }) => (
            <li key={cardId} className="deck-editor__starter-deck-item">
              <button
                type="button"
                onClick={() => setEnlarged(card)}
                aria-label={t('deckEditor.enlargeTheCard', { name: card.name })}
                className="deck-editor__starter-deck-button"
              >
                <CardImage card={card} className="deck-editor__starter-deck-card-image" />
              </button>
              {copies > 1 && (
                <span className="deck-editor__starter-deck-label">×{copies}</span>
              )}
            </li>
          ))}
        </ul>
      </div>
      {enlarged && <EnlargedCard card={enlarged} onClose={() => setEnlarged(null)} />}
    </AppLayout>
  )
}

/**
 * The deck editor: available cards, cards in the deck, counters and saving.
 *
 * @param {object} props - the component props
 * @param {string|number} [props.id] - id of the deck to edit (none = new deck)
 * @param {string[]} props.echoes
 * @param {string} [props.initialName='']
 * @param {{ cardId: number, copies: number }[]} [props.initialCards=[]]
 * @returns {JSX.Element}
 */
function Editor({ id, echoes, initialName = '', initialCards = [] }) {
  const { t, label } = useLanguage()
  const navigate = useNavigate()
  // echoes.join() = "Sapienza,Oblio": this way the request starts again only if the Echoes really change
  const echoesKey = echoes.join()
  const [cardList, setCardList] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)

  /** Downloads the cards you own of the 2 Echoes */
  async function loadCards() {
    try {
      setCardList(await getAvailableCards(echoesKey.split(',')))
      setError(null)
    } catch (err) {
      setError(err)
    } finally {
      setLoading(false)
    }
  }

  // [echoesKey] = again only if the Echoes change
  useEffect(() => {
    loadCards()
  }, [echoesKey])

  // The cards in the deck: { idOfCard: copies }. The insertion order is the order in the tray.
  const [inDeck, setInDeck] = useState(() =>
    Object.fromEntries(initialCards.map(({ cardId, copies }) => [cardId, copies])),
  )
  const [filters, setFilters] = useState(NO_FILTERS)
  const [filtersOpen, setFiltersOpen] = useState(false)
  const [nameOpen, setNameOpen] = useState(false)
  const [enlarged, setEnlarged] = useState(null) // card shown big, to read its effect
  const [name, setName] = useState(initialName)
  const [saving, setSaving] = useState({ inProgress: false, error: null })
  const [deleteOpen, setDeleteOpen] = useState(false)
  const [deleting, setDeleting] = useState({ inProgress: false, error: null })

  // Finds a card by id
  const byId = useMemo(() => Object.fromEntries((cardList ?? []).map((card) => [card.id, card])), [cardList])

  // Deck counts
  const rows = Object.entries(inDeck)
    .map(([idOfCard, copies]) => ({ card: byId[idOfCard], copies }))
    .filter((row) => row.card)
  const totalCards = rows.reduce((sum, r) => sum + r.copies, 0)
  const totalPoints = rows.reduce((sum, r) => sum + r.copies * r.card.points, 0)
  const missing = DECK_RULES.cards - totalCards
  const pointsOver = totalPoints - DECK_RULES.points
  const valid = missing === 0 && pointsOver <= 0

  // The tray: one box for every copy (e.g. ×2 → 2 boxes)
  const tray = rows.flatMap(({ card, copies }) => Array.from({ length: copies }, () => card))

  // How many copies of a card you can still add
  const copyLimit = (card) => Math.min(card.amount, DECK_RULES.copies)

  /** Adds one copy of a card to the deck. */
  function addCard(card) {
    const copies = inDeck[card.id] ?? 0
    if (copies >= copyLimit(card) || totalCards >= DECK_RULES.cards) return
    setInDeck({ ...inDeck, [card.id]: copies + 1 })
  }

  /** Removes one copy of a card from the deck. */
  function removeCard(idOfCard) {
    const { [idOfCard]: copies, ...others } = inDeck
    setInDeck(copies > 1 ? { ...inDeck, [idOfCard]: copies - 1 } : others)
  }

  /** Saves the deck (new or edited) and goes back to the deck list. */
  async function save() {
    setSaving({ inProgress: true, error: null })
    try {
      await saveDeck(
        { name: name.trim(), echoes, cardList: rows.map(({ card, copies }) => ({ cardId: card.id, copies })) },
        id,
      )
      navigate('/collection/decks')
    } catch {
      setSaving({ inProgress: false, error: t('deckEditor.saveFailed') })
    }
  }

  const title = id ? initialName : t('newDeck.newDeck')
  const visibleCards = cardList ? filterCards(cardList, filters) : []
  const filterCount = countFilters(filters)
  const closeFilters = () => setFiltersOpen(false)
  const closeName = () => setNameOpen(false)
  const closeDelete = () => setDeleteOpen(false)

  /** Deletes the deck (only when editing an existing one) and goes back to the deck list. */
  async function removeDeck() {
    setDeleting({ inProgress: true, error: null })
    try {
      await deleteDeck(id)
      navigate('/collection/decks')
    } catch {
      setDeleting({ inProgress: false, error: t('deckEditor.deleteFailed') })
    }
  }

  return (
    <AppLayout
      activePage="collection"
      mobileBackground="/images/deck-background.png"
      desktopBackground="/images/deck-background-desktop.png"
      hideMobileMenu
    >
      <div className="deck-editor__editor-box">
        {/* Mobile: deck panel fixed at the top */}
        <div className="deck-editor__editor-column">
          <div className="deck-editor__editor-row">
            <Link to="/collection/decks" className="deck-editor__editor-link">{t('deckEditor.decks')}</Link>
            <h1 className="deck-editor__editor-title">{title}</h1>
            {id && (
              <button
                type="button"
                onClick={() => setDeleteOpen(true)}
                className="deck-editor__editor-button"
              >{t('deckEditor.delete')}</button>
            )}
          </div>
          <Counters echoes={echoes} totalCards={totalCards} totalPoints={totalPoints} pointsOver={pointsOver} />
          <Tray cardList={tray} onRemove={removeCard} />
          {pointsOver > 0 && <PointsNotice />}
        </div>

        {/* Desktop: header */}
        <div className="deck-editor__editor-column-2">
          <h1 className="deck-editor__editor-title-2">{title}</h1>
          <p>
            {id ? t('deckEditor.editTheCardsOf') : t('deckEditor.step2Of2')}{' '}{t('deckEditor.addCardsOf', { cards: DECK_RULES.cards, value: echoes.map(label).join(' + ') })}</p>
          <Link to="/collection/decks" className="deck-editor__editor-link-2">{t('deckEditor.decks')}</Link>
        </div>

        <div className="deck-editor__editor-column-3">
          {/* Your collection (only the 2 Echoes) */}
          <section className="deck-editor__editor-section">
            <div className="deck-editor__editor-row-2">
              <div className="deck-editor__editor-column-4">
                <h2 className="deck-editor__editor-heading">{t('deckEditor.yourCollection')}</h2>
                <p className="deck-editor__editor-caption">{t('deckEditor.only', { value: echoes.map(label).join(' + ') })}</p>
              </div>
              <Button variant="secondary" onClick={() => setFiltersOpen(true)} className="deck-editor__editor-button-2">{t('deckEditor.filters', { value: filterCount > 0 ? ` (${filterCount})` : '' })}
              </Button>
            </div>

            {loading && (
              <div className="deck-editor__editor-grid">
                {[1, 2, 3].map((n) => (
                  <Skeleton key={n} className="deck-editor__editor-skeleton" />
                ))}
              </div>
            )}
            {error && <ErrorMessage />}
            {cardList && visibleCards.length === 0 && <p>{t('deckEditor.noCardMatchesThe')}</p>}

            {visibleCards.length > 0 && (
              <ul className="deck-editor__editor-list">
                {visibleCards.map((card) => {
                  const copies = inDeck[card.id] ?? 0
                  return (
                    <li key={card.id}>
                      <DeckCard
                        card={card}
                        copies={copies}
                        limit={copyLimit(card)}
                        deckFull={totalCards >= DECK_RULES.cards}
                        onAdd={() => addCard(card)}
                        onZoom={() => setEnlarged(card)}
                      />
                    </li>
                  )
                })}
              </ul>
            )}
          </section>

          {/* Desktop: "Il tuo mazzo" (your deck) on the right */}
          <aside className="deck-editor__editor-aside">
            <h2 className="deck-editor__editor-heading-2">{t('deckEditor.yourDeck')}</h2>
            <Bar label={t('deckEditor.cards')} value={totalCards} maximum={DECK_RULES.cards} text={`${totalCards}/${DECK_RULES.cards}`} />
            <Bar label={t('deckEditor.totalCost')} value={totalPoints} maximum={DECK_RULES.points} text={t('api.deckPoints', { count: totalPoints, total: DECK_RULES.points })} over={pointsOver > 0} />
            <p className="deck-editor__editor-caption-2">{t('deckEditor.rulesOnlyTheChosen', { echoes: DECK_RULES.echoes, copies: DECK_RULES.copies })}{' '}
              {t('deckEditor.points', { points: DECK_RULES.points })}</p>
            {/* With many cards the list scrolls inside, so "Salva" (save) stays visible */}
            <ul className="deck-editor__editor-list-2">
              {rows.map(({ card, copies }) => (
                <li key={card.id} className="deck-editor__editor-item">
                  <span className="deck-editor__editor-label">{card.name}</span>
                  <span className="deck-editor__editor-label-2">
                    {card.points === 1 ? t('deckEditor.onePoint') : t('deckEditor.points', { points: card.points })}
                  </span>
                  <span className="deck-editor__editor-label-3">×{copies}</span>
                  <button
                    type="button"
                    onClick={() => removeCard(card.id)}
                    aria-label={t('deckEditor.removeOneCopyOf', { name: card.name })}
                    className="deck-editor__editor-button-3"
                  >
                    −
                  </button>
                </li>
              ))}
            </ul>
            <DeckStatus missing={missing} pointsOver={pointsOver} />
            <Button onClick={() => setNameOpen(true)} disabled={!valid} className="deck-editor__editor-button-4">{t('deckEditor.saveDeck')}</Button>
            {id && (
              <Button variant="destructive" onClick={() => setDeleteOpen(true)} className="deck-editor__editor-button-5">{t('deckEditor.deleteDeck')}</Button>
            )}
          </aside>
        </div>
      </div>

      {/* Mobile: bottom bar with the status and "Salva mazzo" */}
      <div className="deck-editor__editor-row-3">
        <p className={`deck-editor__editor-caption-3 ${pointsOver > 0 ? 'deck-editor__editor-caption-3--has-points-over' : ''}`} aria-live="polite">
          {pointsOver > 0
            ? t('deckEditor.pointsOverTheLimit', { pointsOver, points: DECK_RULES.points })
            : missing > 0
              ? (missing === 1 ? t('deckEditor.oneCardMissing') : t('deckEditor.cardsMissing', { missing }))
              : t('deckEditor.deckComplete')}
        </p>
        <Button onClick={() => setNameOpen(true)} disabled={!valid} className="deck-editor__editor-button-6">{t('deckEditor.saveDeck')}</Button>
      </div>

      {filtersOpen && cardList && (
        <CardFiltersModal
          cardList={cardList}
          filters={filters}
          onClose={closeFilters}
          onApply={(newOnes) => {
            setFilters(newOnes)
            setFiltersOpen(false)
          }}
        />
      )}

      {/* Give the deck a name */}
      {enlarged && <EnlargedCard card={enlarged} onClose={() => setEnlarged(null)} />}

      {nameOpen && (
        <Modal title={t('deckEditor.giveTheDeckA')} onClose={closeName}>
          <p className="deck-editor__editor-text">{t('deckEditor.theDeckIsComplete', { totalCards, totalPoints, points: DECK_RULES.points, value: echoes.map(label).join(' + ') })}</p>
          <label className="deck-editor__editor-label-4">{t('deckEditor.deckName')}{' '}<input
              type="text"
              value={name}
              onChange={(event) => setName(event.target.value)}
              maxLength={DECK_RULES.nameLength}
              className="deck-editor__editor-input"
            />
          </label>
          <p className="deck-editor__editor-caption-4">{t('deckEditor.atMostCharactersYou', { nameLength: DECK_RULES.nameLength })}</p>
          <Button onClick={save} disabled={!name.trim() || saving.inProgress}>
            {saving.inProgress ? t('deckEditor.saving') : t('deckEditor.saveDeck')}
          </Button>
          <Button variant="secondary" onClick={closeName}>{t('deckEditor.backToTheDeck')}</Button>
          {saving.error && <ErrorMessage text={saving.error} />}
        </Modal>
      )}

      {/* Delete the deck (only when editing) */}
      {deleteOpen && (
        <Modal title={name ? t('deckEditor.deleteNamed', { name }) : t('deckEditor.deleteTheDeck')} onClose={closeDelete}>
          <p className="deck-editor__editor-text-2">{t('deckEditor.theDeckWillBe')}</p>
          <Button variant="destructive" onClick={removeDeck} disabled={deleting.inProgress}>
            {deleting.inProgress ? t('deckEditor.deleting') : t('deckEditor.deleteDeck')}
          </Button>
          <Button variant="secondary" onClick={closeDelete}>{t('deckEditor.cancel')}</Button>
          {deleting.error && <ErrorMessage text={deleting.error} />}
        </Modal>
      )}
    </AppLayout>
  )
}

/**
 * Pills at the top: cards, points and the 2 Echoes
 *
 * @param {object} props - the component props
 * @param {string[]} props.echoes
 * @param {number} props.totalCards
 * @param {number} props.totalPoints
 * @param {number} props.pointsOver
 * @returns {JSX.Element}
 */
function Counters({ echoes, totalCards, totalPoints, pointsOver }) {
  const { t, label } = useLanguage()
  const pill = 'deck-editor__pill'
  return (
    <div className="deck-editor__counters">
      <span className={`${pill} deck-editor__counters-label`}>
        {t('deckEditor.cardsCount', { count: totalCards, total: DECK_RULES.cards })}
      </span>
      <span className={`${pill} ${pointsOver > 0 ? 'deck-editor__counters-label-2--has-points-over' : 'deck-editor__counters-label-2--not-has-points-over'}`}>
        {t('api.deckPoints', { count: totalPoints, total: DECK_RULES.points })}
      </span>
      {echoes.map((name) => {
        const echo = findEcho(name)
        return (
          <span key={name} className={`${pill} deck-editor__counters-label-3 ${echo?.border} ${echo?.text}`}>
            {label(name)}
          </span>
        )
      })}
    </div>
  )
}

/**
 * The "tray": 30 boxes on 2 rows. Tap a card to remove it.
 *
 * @param {object} props - the component props
 * @param {object[]} props.cardList
 * @param {Function} props.onRemove
 * @returns {JSX.Element}
 */
function Tray({ cardList, onRemove }) {
  const { t } = useLanguage()
  const boxes = Array.from({ length: DECK_RULES.cards }, (_, i) => cardList[i])
  return (
    <div className="deck-editor__tray">
      <ul className="deck-editor__tray-list">
        {boxes.map((card, i) => (
          <li key={i}>
            {card ? (
              <button type="button" onClick={() => onRemove(card.id)} aria-label={t('deckEditor.remove', { name: card.name })} className="deck-editor__tray-button">
                <CardImage card={card} className="deck-editor__tray-card-image" />
              </button>
            ) : (
              <span className="deck-editor__tray-label" />
            )}
          </li>
        ))}
      </ul>
    </div>
  )
}

/**
 * A collection card: tap it to add it to the deck,
 * or tap the magnifying glass to see it big (and read its effect)
 *
 * @param {object} props - the component props
 * @param {object} props.card
 * @param {number} props.copies - copies already in the deck
 * @param {number} props.limit - copies you can still add
 * @param {boolean} props.deckFull
 * @param {Function} props.onAdd
 * @param {Function} props.onZoom - opens the enlarged card
 * @returns {JSX.Element}
 */
function DeckCard({ card, copies, limit, deckFull, onAdd, onZoom }) {
  const { t, label } = useLanguage()
  const soldOut = copies >= limit
  const echo = findEcho(card.echo)
  let desktopStatus = t('deckEditor.notInDeck')
  if (copies > 0) desktopStatus = copies >= card.amount ? t('deckEditor.inDeckAll', { copies }) : t('deckEditor.inDeckOf', { copies, limit })

  return (
    <div className="deck-editor__deck-card-box">
      <button
        type="button"
        onClick={onAdd}
        disabled={soldOut || deckFull}
        aria-label={t('deckEditor.add', { name: card.name })}
        className="deck-editor__deck-card"
      >
        <span className={`deck-editor__deck-card-label ${soldOut ? 'deck-editor__deck-card-label--sold-out' : ''}`}>
          <CardImage card={card} className="deck-editor__deck-card-card-image" />
          <span className="deck-editor__deck-card-label-2">
            ×{card.amount}
          </span>
          {copies > 0 && (
            <span className="deck-editor__deck-card-label-3">{t('deckEditor.inTheDeck', { copies })}
            </span>
          )}
        </span>
        <span className="deck-editor__deck-card-label-4">{card.name}</span>
        <span className={`${echo?.text} deck-editor__deck-card-label-5`}>
          {card.points === 1 ? t('deckEditor.onePoint') : t('deckEditor.points', { points: card.points })} · {label(card.echo)}
        </span>
        <span className="deck-editor__deck-card-label-6">{desktopStatus}</span>
      </button>
      {/* Outside the "add" button: it works also when the card cannot be added */}
      <button
        type="button"
        onClick={onZoom}
        aria-label={t('deckEditor.zoom', { name: card.name })}
        className="deck-editor__deck-card-zoom"
      >
        <img src="/icons/zoom.svg" alt="" width="18" height="18" />
      </button>
    </div>
  )
}

/**
 * Progress bar (desktop): Cards and Total cost
 *
 * @param {object} props - the component props
 * @param {string} props.label
 * @param {number} props.value
 * @param {number} props.maximum
 * @param {string} props.text
 * @param {boolean} [props.over=false]
 * @returns {JSX.Element}
 */
function Bar({ label, value, maximum, text, over = false }) {
  return (
    <div className="deck-editor__bar">
      <div className="deck-editor__bar-row">
        <span>{label}</span>
        <span className={over ? 'deck-editor__bar-label--over' : ''}>{text}</span>
      </div>
      <div className="deck-editor__bar-box">
        <div className={`deck-editor__bar-box-2 ${over ? 'deck-editor__bar-box-2--over' : 'deck-editor__bar-box-2--not-over'}`} style={{ width: `${Math.min(100, (value / maximum) * 100)}%` }} />
      </div>
    </div>
  )
}

/**
 * Warning when the deck goes over the maximum points.
 *
 * @returns {JSX.Element}
 */
function PointsNotice() {
  const { t } = useLanguage()
  return (
    <p role="alert" className="deck-editor__points-notice">
      <span aria-hidden="true" className="deck-editor__points-notice-label">⚠</span>{t('deckEditor.youWentOverThe')}</p>
  )
}

/**
 * Message under the list (desktop)
 *
 * @param {object} props - the component props
 * @param {number} props.missing
 * @param {number} props.pointsOver
 * @returns {JSX.Element}
 */
function DeckStatus({ missing, pointsOver }) {
  const { t } = useLanguage()
  if (pointsOver > 0) return <PointsNotice />
  if (missing > 0) {
    return (
      <p className="deck-editor__deck-status-caption">{missing === 1 ? t('deckEditor.oneCardToComplete') : t('deckEditor.cardsToComplete', { missing })}</p>
    )
  }
  return (
    <p className="deck-editor__deck-status-caption-2">{t('deckEditor.deckCompleteYouCan')}</p>
  )
}
