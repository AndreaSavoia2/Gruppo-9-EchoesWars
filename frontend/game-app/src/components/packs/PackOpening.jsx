import { useEffect, useRef, useState } from 'react'
import { useLanguage } from '../../i18n/LanguageContext'
import CardImage from '../card/CardImage'
import './pack-opening.scss'
import './PackOpening.scss'

// How long the opening phases last (milliseconds)
const SHAKE_MS = 420 // the pack shakes
const TEAR_MS = 600 // the strip at the top flies away

// Below the tablet breakpoint (48em) the cards are shown one at a time, big
const MOBILE_QUERY = '(max-width: 47.99em)'

/**
 * true if the user asked the system to reduce animations
 * @returns {boolean}
 */
const reducedMotion = () => window.matchMedia?.('(prefers-reduced-motion: reduce)').matches ?? false

/**
 * true on a phone screen; it updates when the screen changes size (e.g. rotation)
 * @returns {boolean}
 */
function useIsMobile() {
  const [mobile, setMobile] = useState(() => window.matchMedia?.(MOBILE_QUERY).matches ?? false)
  useEffect(() => {
    const query = window.matchMedia?.(MOBILE_QUERY)
    if (!query) return
    const update = () => setMobile(query.matches)
    query.addEventListener('change', update)
    return () => query.removeEventListener('change', update)
  }, [])
  return mobile
}

/**
 * Pack opening, full screen.
 *   1. closed pack on the magic circle → it opens with a CLICK (or Enter),
 *      or by dragging along the top edge to tear it
 *   2. the pack shakes, the strip flies away, rays of light come out
 *   3. the cards come out in a fan, face down: the back glows if it is Rare (blue) or Legendary (gold)
 *   4. one card is flipped at a time (or "Gira tutte"); the legendary one has sparkles and an announcement
 *      On mobile: ONE big card at a time, with "Carta successiva" after flipping it
 *   5. when they are all flipped: summary, "Vedi le carte" and "Torna alle buste"
 *      On mobile the summary is a page of its own, with all the cards found
 * With more packs ("Busta 1 di 3") steps 1-4 are repeated for every pack:
 * the player tears every pack open, then "Busta successiva" brings the next closed pack.
 * After the last pack comes the summary page with ALL the cards found.
 * The style is in pack-opening.scss ("opening-" classes).
 *
 * @param {object} props - the component props
 * @param {{ cardList: object[], summary: string }[]} props.packs - one item for every pack opened:
 *   its cards (rarity: "Comune" | "Rara" | "Leggendaria"; isNew: true if you did not have it)
 *   and its sentence like "3 comuni, 1 rara e 1 leggendaria."
 * @param {string} props.summary - the same sentence for all the packs together
 * @param {Function} props.onDone - called by the "Vedi le carte" button
 * @param {Function} props.onBack - called by the "Torna alle buste" button
 * @returns {JSX.Element}
 */
export default function PackOpening({ packs, summary, onDone, onBack }) {
  const { t, label } = useLanguage()
  const [phase, setPhase] = useState('closed') // 'closed' → 'opening' → 'cards' → 'summary' (mobile only)
  const [open, setOpen] = useState(false) // the strip at the top is flying away
  const [flippedSet, setFlippedSet] = useState(() => new Set())
  const [announcement, setAnnouncement] = useState('')
  const [shaking, setShaking] = useState(false) // true for a moment: the stage shakes
  const [tear, setTear] = useState(0) // 0…1 how much it is torn
  const [hint, setHint] = useState('packOpening.hintStart')
  const dragRef = useRef(null)
  const packRef = useRef(null)
  const handRef = useRef(null)

  const mobile = useIsMobile()
  const [current, setCurrent] = useState(0) // mobile: the card shown
  const [packIndex, setPackIndex] = useState(0) // the pack being opened
  const { cardList, summary: packSummary } = packs[packIndex]
  const allCards = packs.flatMap((pack) => pack.cardList) // for the final summary
  const manyPacks = packs.length > 1
  const lastPack = packIndex === packs.length - 1
  const allFlipped = flippedSet.size === cardList.length
  const fan = cardList.length <= 5

  // While the opening is on screen the page underneath does not scroll
  useEffect(() => {
    const before = document.body.style.overflow
    document.body.style.overflow = 'hidden'
    return () => { document.body.style.overflow = before }
  }, [])

  // At the start the keyboard focus goes on the pack; when the cards come out, on the first card
  // (on mobile also when the next card arrives; in the summary, on the first button)
  useEffect(() => {
    if (phase === 'closed') packRef.current?.focus()
    if (phase === 'cards' || phase === 'summary') handRef.current?.querySelector('button')?.focus()
  }, [phase, current, packIndex])

  /** Opens the pack: shake → strip flying away + light → cards. */
  function openPack() {
    if (phase !== 'closed') return
    setPhase('opening')
    setHint('')
    const reduced = reducedMotion()
    setTimeout(() => setOpen(true), reduced ? 0 : SHAKE_MS)
    setTimeout(() => setPhase('cards'), reduced ? 150 : SHAKE_MS + TEAR_MS)
  }

  // ---- Tearing with the finger or the mouse ----
  // A click (moves less than 6 px) opens straight away; a drag along the top edge tears it.
  /** Pointer pressed on the pack: remembers where the drag started. */
  function onDown(event) {
    if (phase !== 'closed') return
    const r = event.currentTarget.getBoundingClientRect()
    dragRef.current = {
      x0: event.clientX,
      y0: event.clientY,
      width: r.width,
      atTop: event.clientY - r.top < r.height * 0.35,
      moved: false,
    }
    event.currentTarget.setPointerCapture(event.pointerId)
  }
  /** Pointer moving: along the top edge it tears the pack. */
  function onMove(event) {
    const t = dragRef.current
    if (!t) return
    if (Math.abs(event.clientX - t.x0) + Math.abs(event.clientY - t.y0) > 6) t.moved = true
    if (!t.atTop || !t.moved) return
    const p = Math.min(Math.max((event.clientX - t.x0) / (t.width * 0.8), 0), 1)
    setTear(p)
    if (p >= 1) {
      dragRef.current = null
      openPack()
    }
  }
  /** Pointer released: a click opens the pack, a short drag shows a hint. */
  function onUp() {
    const t = dragRef.current
    if (!t) return
    dragRef.current = null
    if (!t.moved) return openPack() // it was a click
    setTear(0)
    setHint('packOpening.hintAlmost')
  }

  /**
   * Flips a card. If it is legendary: announcement, sparkles and shaking.
   * @param {number} i - position of the card
   * @returns {void}
   */
  function flip(i) {
    if (flippedSet.has(i)) return
    setFlippedSet((before) => new Set(before).add(i))
    if (cardList[i].rarity === 'Leggendaria') {
      setAnnouncement('Leggendaria!')
      setShaking(true)
      setTimeout(() => setShaking(false), 400)
    }
  }

  /** Flips the remaining cards, one after the other. */
  function flipAll() {
    cardList.forEach((_, i) => {
      if (!flippedSet.has(i)) setTimeout(() => flip(i), i * 220)
    })
  }

  /** Brings the next pack, closed: the player has to tear it open too. */
  function nextPack() {
    setPackIndex(packIndex + 1)
    setPhase('closed')
    setOpen(false)
    setFlippedSet(new Set())
    setAnnouncement('')
    setTear(0)
    setHint('packOpening.hintStart')
    setCurrent(0)
  }

  /** After the cards of a pack: the next pack, or the summary after the last one. */
  function afterPack() {
    setAnnouncement('')
    if (lastPack) setPhase('summary')
    else nextPack()
  }

  /** Mobile: from the current card to the next one; after the last card, the next pack or the summary. */
  function next() {
    setAnnouncement('')
    if (current < cardList.length - 1) setCurrent(current + 1)
    else afterPack()
  }

  /** Mobile: skips the remaining cards of this pack (the next pack still has to be torn open). */
  function skipPack() {
    setFlippedSet(new Set(cardList.map((_, i) => i)))
    afterPack()
  }

  // Mobile: text of the button after the last card of a pack
  const afterPackLabel = lastPack ? t('packOpening.seeSummary') : t('packOpening.nextPack')

  /**
   * One card of the opening (face down, it turns when tapped).
   * @param {object} card
   * @param {number} i - position of the card
   * @param {boolean} [single=false] - mobile: the big card alone
   * @returns {JSX.Element}
   */
  function renderCard(card, i, single = false) {
    const pos = i - (cardList.length - 1) / 2 // -2 … 2 with 5 cards
    const flipped = flippedSet.has(i)
    const rarity = card.rarity === 'Rara' ? 'opening-rare' : card.rarity === 'Leggendaria' ? 'opening-legendary' : ''
    return (
      <li key={`${card.id ?? 'c'}-${i}`} className="pack-opening__item">
        <button
          type="button"
          onClick={() => flip(i)}
          aria-label={flipped ? t(card.isNew ? 'packOpening.cardNew' : 'packOpening.card', { name: card.name, rarity: label(card.rarity) }) : t('packOpening.cardFaceDownFlip', { value: i + 1 })}
          className={`opening-card ${rarity} ${flipped ? 'opening-flipped' : ''} ${single ? 'opening-single' : ''}`}
          style={{ '--opening-i': single ? 0 : i, '--opening-pos': pos, '--opening-y': `${Math.abs(pos) * 10}px` }}
        >
          <span className="opening-faces">
            <span className="opening-face opening-back">
              <img src="/icons/star.png" alt="" />
            </span>
            <span className="opening-face opening-front">
              <CardImage card={card} className="pack-opening__card-image" />
              {card.isNew && <span className="opening-new">{t('packOpening.new')}</span>}
              {flipped && card.rarity === 'Leggendaria' && <Sparkles />}
            </span>
          </span>
        </button>
      </li>
    )
  }

  // Buttons at the end of the opening (desktop: under the cards; mobile: in the summary)
  const endButtons = (
    <>
      <button type="button" className="opening-button opening-primary" onClick={onDone}>{t('packOpening.seeTheCards')}</button>
      <button type="button" className="opening-button" onClick={onBack}>{t('packOpening.backToPacks')}</button>
    </>
  )

  // Summary (mobile; on desktop only with more packs): all the cards found, small, with the sentence and the buttons
  if (phase === 'summary') {
    return (
      <div className="opening-screen" role="dialog" aria-modal="true" aria-label={t('packOpening.packOpening')}>
        <div className="opening-stage opening-summary">
          <h2 className="opening-summary-title">{t('packOpening.summaryTitle', { count: allCards.length })}</h2>
          {summary && <p className="opening-pill">{summary}</p>}
          <ul className="opening-summary-grid" aria-label={t('packOpening.cardsFound')}>
            {allCards.map((card, i) => (
              <li key={`${card.id ?? 'c'}-${i}`} className="opening-summary-card">
                <CardImage card={card} className="pack-opening__card-image" />
                {card.isNew && <span className="opening-new">{t('packOpening.new')}</span>}
              </li>
            ))}
          </ul>
          <div ref={handRef} className="opening-controls">{endButtons}</div>
        </div>
      </div>
    )
  }

  return (
    <div className="opening-screen" role="dialog" aria-modal="true" aria-label={t('packOpening.packOpening')}>
      <div className={`opening-stage ${shaking ? 'opening-tremble' : ''}`}>
        <div className={`opening-rays ${open ? 'opening-lit' : ''}`} />

        {/* More packs: which one is being opened */}
        {manyPacks && (
          <p className="opening-pill" aria-live="polite">{t('packOpening.packOf', { value: packIndex + 1, total: packs.length })}</p>
        )}

        <p className="opening-announcement" aria-live="polite">
          {announcement && <span className="opening-pill">{announcement}</span>}
        </p>

        {phase !== 'cards' ? (
          <button
            key={packIndex}
            ref={packRef}
            type="button"
            aria-label={t('packOpening.openThePack')}
            className={`opening-pack ${tear > 0 ? 'opening-pulling' : ''} ${phase === 'opening' && !open ? 'opening-shake' : ''} ${open ? 'opening-opened' : ''}`}
            style={tear > 0 && phase === 'closed' ? { transform: `rotate(${tear * 2}deg)` } : undefined}
            onPointerDown={onDown}
            onPointerMove={onMove}
            onPointerUp={onUp}
            onKeyDown={(event) => {
              if (event.key === 'Enter' || event.key === ' ') {
                event.preventDefault()
                openPack()
              }
            }}
          >
            <img className="opening-pack-bottom" src="/images/pack.png" alt="" />
            <img className="opening-pack-top" src="/images/pack.png" alt="" />
            {phase === 'closed' && (
              <span className="opening-tear" aria-hidden="true">
                <i style={{ width: `${tear * 100}%` }} />
              </span>
            )}
          </button>
        ) : (
          mobile ? (
            <>
              {/* Mobile: one big card at a time. key = the card: every card comes in with its animation */}
              <p className="opening-pill" aria-live="polite">{t('packOpening.cardOf', { value: current + 1, total: cardList.length })}</p>
              <ul ref={handRef} key={current} className="opening-hand" aria-label={t('packOpening.cardsFound')}>
                {renderCard(cardList[current], current, true)}
              </ul>
            </>
          ) : (
            <ul ref={handRef} className={`opening-hand ${fan ? 'opening-fan' : ''}`} aria-label={t('packOpening.cardsFound')}>
              {cardList.map((card, i) => renderCard(card, i))}
            </ul>
          )
        )}

        {/* Hints and controls at the bottom */}
        <div className="opening-controls" aria-live="polite">
          {phase === 'closed' && hint && <p className="opening-pill">{t(hint)}</p>}
          {/* Mobile: flip the card, then the next one; "Salta" goes straight to the summary */}
          {phase === 'cards' && mobile && !flippedSet.has(current) && (
            <>
              <p className="opening-pill">{t('packOpening.tapTheCard')}</p>
              <button type="button" className="opening-button" onClick={skipPack}>
                {lastPack ? t('packOpening.skip') : t('packOpening.skipPack')}
              </button>
            </>
          )}
          {phase === 'cards' && mobile && flippedSet.has(current) && (
            <button type="button" className="opening-button opening-primary" onClick={next}>
              {current < cardList.length - 1 ? t('packOpening.nextCard') : afterPackLabel}
            </button>
          )}
          {/* Desktop: all the cards together */}
          {phase === 'cards' && !mobile && !allFlipped && (
            <>
              <p className="opening-pill">{t('packOpening.tapACardTo')}</p>
              <button type="button" className="opening-button" onClick={flipAll}>{t('packOpening.flipAll')}</button>
            </>
          )}
          {/* Desktop: one pack only → the buttons at the end; more packs → next pack, then the summary page */}
          {phase === 'cards' && !mobile && allFlipped && (
            <>
              {packSummary && <p className="opening-pill">{packSummary}</p>}
              {manyPacks ? (
                <button type="button" className="opening-button opening-primary" onClick={afterPack}>
                  {lastPack ? t('packOpening.seeSummary') : t('packOpening.nextPack')}
                </button>
              ) : endButtons}
            </>
          )}
        </div>
      </div>
    </div>
  )
}

/**
 * Golden sparkles flying away from the legendary card (18, in a circle).
 * @returns {JSX.Element}
 */
function Sparkles() {
  return (
    <span aria-hidden="true">
      {Array.from({ length: 18 }, (_, k) => {
        const angle = (k / 18) * Math.PI * 2
        const distance = 70 + (k % 3) * 25
        return (
          <span
            key={k}
            className="opening-sparkle"
            style={{ '--opening-dx': `${Math.cos(angle) * distance}px`, '--opening-dy': `${Math.sin(angle) * distance}px` }}
          />
        )
      })}
    </span>
  )
}
