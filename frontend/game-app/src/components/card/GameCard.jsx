import { useId, useLayoutEffect, useRef } from 'react'
import { useLanguage } from '../../i18n/LanguageContext'
import { CARD_ZONES, normalizeCard } from '../../data/cards'
import { translate, translateValue } from '../../i18n/translate'
import './GameCard.scss'

/**
 * A game card, built in LAYERS (all the images come from the backend):
 *
 *   layer 1 (bottom): the illustration       → changes for every card        (illustrationUrl)
 *   layer 2:          the frame              → one per rarity                (frameUrl)
 *   layer 3:          the Echo colour        → mask painted with the colour  (frameMaskUrl + echoesColor)
 *   layer 4:          school and Echo icons  → small images in the band      (schoolIconMobileUrl, echoesIconMobileUrl)
 *   layer 5 (top):    the texts              → cost, name, school, echo, description, ATK, DEF
 *
 * Why layers and not a single image? With 3 frames + 1 mask per rarity the backend can make
 * every Echo colour, and the texts come from the backend: if a number changes there is no need to redraw anything.
 *
 * The card adapts to ANY width: all the sizes are in "card points"
 * (the card is 750 × 1050 points) and 1 point = card width / 750.
 * Just give the width with className, e.g. <GameCard card={...} className="w-40" />
 *
 * Expected data (made by cardFromBackend in src/api/backend.js):
 * {
 *   "code": "DOM01", "name": "Cadetto",
 *   "atk": 5, "def": 4, "cost": 3,
 *   "echo": "Dominio", "school": "Guerriero", "rarity": "Comune",
 *   "effect": { "name": "Assalto", "text": "…" },   // or null
 *   "description": "Giovane recluta…",               // used when there is no effect
 *   "illustration": "https://…/illustrations/DOM01.webp",   // or null (shows a placeholder)
 *   "frame": "https://…/frames/COMMON.webp", "frameMask": "https://…/masks/COMMON.webp",
 *   "echoColor": "#B3261E", "echoIcon": "https://…", "schoolIcon": "https://…"
 * }
 * def: if the DEF dropped in battle, pass the current DEF (e.g. { ...card, def: 1 }).
 *
 * @param {object} props - the component props
 * @param {object} props.card
 * @param {string} [props.className='game-card--full-width']
 * @returns {JSX.Element}
 */
export default function GameCard({ card: rawCard, className = 'game-card--full-width' }) {
  const { t, label } = useLanguage()
  const card = normalizeCard(rawCard)
  const z = CARD_ZONES
  const rootEl = useRef(null)
  // Unique id for the SVG colour filter (letters and numbers only, so that url(#id) always works)
  const tintId = 'tint' + useId().replace(/[^a-zA-Z0-9]/g, '')

  // Position calculations (as in the shared card.html file)
  const bandY = z.artBottom + (z.text[1] - z.artBottom) * 0.42 // "School · Echo" band
  const statsY = z.text[3] + 8 // ATK and DEF at the bottom

  // Long texts shrink until they fit in their space
  useLayoutEffect(() => {
    const el = rootEl.current
    if (!el) return
    const fit = () => shrinkTexts(el)
    fit()
    document.fonts?.ready.then(fit) // recalculate when the fonts are loaded
    // ...and when the card changes size (e.g. it was hidden and now it is visible)
    const observer = new ResizeObserver(fit)
    observer.observe(el)
    return () => observer.disconnect()
  }, [card.name, card.description, card.effect?.name])

  return (
    <article
      ref={rootEl}
      aria-label={screenReaderText(card)}
      className={`game-card ${card.frame ? 'game-card--frame' : 'game-card--not-frame'} ${className}`}
      style={{ '--u': 'calc(100cqw / 750)' }}
    >
      {/* 0. No frame from the backend: a simple dark card with a gold border, so the white texts stay readable */}
      {!card.frame && <div className="game-card__box" />}

      {/* 1. Illustration (or placeholder) */}
      {card.illustration ? (
        <img src={card.illustration} alt="" className="game-card__image" style={zone(z.art[0], z.art[1] - 6, z.art[2], z.artBottom + 6)} />
      ) : (
        <div
          className="game-card__grid"
          style={{ ...zone(z.art[0], z.art[1] - 6, z.art[2], z.artBottom + 6), fontSize: u(26) }}
        >{t('gameCard.illustration')}</div>
      )}

      {/* 2. Frame of the rarity */}
      {card.frame && <img src={card.frame} alt="" className="game-card__image-2" />}

      {/* 3. Echo colour: the mask (white shape on transparent) says which parts of the frame to colour.
             The SVG filter paints the white shape with the Echo colour.
             multiply = the colour mixes with the frame, so its texture stays visible.
             Why SVG and not CSS mask-image? mask-image needs CORS headers on the image server, an SVG <image> does not. */}
      {card.frame && card.frameMask && card.echoColor && (
        <svg viewBox="0 0 750 1050" className="game-card__icon" aria-hidden="true">
          <filter id={tintId}>
            <feFlood floodColor={card.echoColor} />
            <feComposite in2="SourceAlpha" operator="in" />
          </filter>
          <image href={card.frameMask} width="750" height="1050" preserveAspectRatio="none" filter={`url(#${tintId})`} />
        </svg>
      )}

      {/* 4. Icons of the school and of the Echo, in the band under the illustration */}
      {card.schoolIcon && <img src={card.schoolIcon} alt="" className="game-card__image-3" style={zone(118, bandY - 28, 174, bandY + 28)} />}
      {card.echoIcon && <img src={card.echoIcon} alt="" className="game-card__image-4" style={zone(440, bandY - 28, 496, bandY + 28)} />}

      {/* 5. Texts. aria-hidden: the screen reader already reads the aria-label of the card */}
      <div aria-hidden="true">
        <StatValue style={zone(56, 50, 136, 130)}>{card.cost}</StatValue>

        <div
          className="game-card__row"
          style={{ ...zone(z.name[0] + 10, z.name[1], z.name[2] - 10, z.name[3]), fontSize: u(40) }}
        >
          {card.name}
        </div>

        <Band style={zone(190, bandY - 25, 392, bandY + 25)}>{t('gameCard.school', { school: label(card.school) })}</Band>
        <Band style={zone(515, bandY - 25, 695, bandY + 25)}>{t('gameCard.echo', { echo: label(card.echo) })}</Band>

        {/* Parchment: effect (if any) or description in italics */}
        <div
          data-fit={card.effect ? 25 : 29}
          className="game-card__row-2"
          style={zone(z.text[0] + 26, z.text[1] + 16, z.text[2] - 26, z.text[3] - 64)}
        >
          <div className="game-card__box-2">
            {card.effect ? (
              <>
                <b className="game-card__b">{t('gameCard.effect', { name: card.effect.name })}</b>
                {card.effect.text && <p>{card.effect.text}</p>}
              </>
            ) : (
              <i className="game-card__i">{card.description}</i>
            )}
          </div>
        </div>

        <StatValue style={zone(135, statsY - 45, 235, statsY + 45)}>{card.atk}</StatValue>
        <StatValue style={zone(515, statsY - 45, 615, statsY + 45)}>{card.def}</StatValue>
      </div>
    </article>
  )
}

/**
 * The sentence the screen reader reads for the card, all together and in order.
 * Example: "Cadetto, Common card. Dominion Echo, Warrior school. Cost 3, ATK 5, DEF 4. No effect. …"
 * (the sentence is in the chosen language because it is read to the user)
 * @param {object} card - card already normalized
 * @returns {string}
 */
export function screenReaderText(card) {
  const parts = [
    card.rarity ? translate('card.nameRarity', { name: card.name, rarity: translateValue(card.rarity) }) : `${card.name}.`,
    [card.echo && translate('card.echo', { echo: translateValue(card.echo) }), card.school && translate('card.school', { school: translateValue(card.school) })]
      .filter(Boolean)
      .join(', ') + '.',
    translate('card.values', { cost: card.cost, atk: card.atk, def: card.def }),
    card.effect ? translate('card.effect', { name: card.effect.name, text: card.effect.text ? `: ${card.effect.text}` : '.' }) : translate('card.noEffect'),
    !card.effect && card.description ? card.description : '',
  ]
  // Removes the empty parts (e.g. ". " if Echo and school are missing)
  return parts.filter((part) => part && part !== '.').join(' ')
}

/**
 * n card points → CSS size
 *
 * @param {number} n
 * @returns {string}
 */
const u = (n) => `calc(${n} * var(--u))`

/**
 * Rectangle from (x0, y0) to (x1, y1) in card points → CSS style
 *
 * @param {number} x0
 * @param {number} y0
 * @param {number} x1
 * @param {number} y1
 * @returns {object}
 */
const zone = (x0, y0, x1, y1) => ({ left: u(x0), top: u(y0), width: u(x1 - x0), height: u(y1 - y0) })

/**
 * Big white numbers: cost, ATK, DEF
 *
 * @param {object} props - the component props
 * @param {object} props.style
 * @param {React.ReactNode} props.children
 * @returns {JSX.Element}
 */
function StatValue({ style, children }) {
  return (
    <div
      className="game-card__stat-value"
      style={{ ...style, fontSize: u(88), textShadow: `0 ${u(3)} ${u(6)} #000a` }}
    >
      {children}
    </div>
  )
}

/**
 * Texts in the coloured band: "Scuola: …" and "Eco: …"
 *
 * @param {object} props - the component props
 * @param {object} props.style
 * @param {React.ReactNode} props.children
 * @returns {JSX.Element}
 */
function Band({ style, children }) {
  return (
    <div
      data-band
      className="game-card__band"
      style={{ ...style, fontSize: u(26) }}
    >
      {children}
    </div>
  )
}

/**
 * Shrinks the text one point at a time until it no longer overflows its space
 *
 * @param {HTMLElement} card - the card element that contains the texts
 * @returns {void}
 */
function shrinkTexts(card) {
  if (!card.clientWidth) return // card hidden: we will try again when it is visible
  card.querySelectorAll('[data-fit]').forEach((el) => {
    let size = Number(el.dataset.fit)
    do {
      el.style.fontSize = u(size--)
    } while (el.firstChild.offsetHeight > el.clientHeight && size > 14)
  })
  card.querySelectorAll('[data-band]').forEach((el) => {
    let size = 26
    do {
      el.style.fontSize = u(size--)
    } while (el.scrollWidth > el.clientWidth && size > 14)
  })
}
