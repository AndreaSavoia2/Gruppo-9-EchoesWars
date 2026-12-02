import { apiGet, apiPost } from './client'
import { allPages, cardFromBackend } from './backend'
import { getAllCards } from './collection'
import { RARITY } from '../data/cards'

// 🔁 Trades: one of your cards for one card of a friend, with the SAME rarity.
//
// The backend sends only the card ids: the card data (name, image, rarity...) comes from the
// public catalog (GET /public/catalogs), downloaded once and kept in memory.
//
// Page format of a "proposal":
// {
//   id: 7,
//   friend: { id: "uuid", name: "@ombra_sette" },   // the OTHER player
//   offered: card,                                  // the card given by WHOEVER MADE the proposal
//   request: card,                                  // the card asked in return
//   expiresOn: "2026-11-23T18:00:00Z",
//   status: "pending" | "accepted" | "declined" | "expired" | "cancelled"
// }

// Backend status → status used by the pages
const STATUSES = { PENDING: 'pending', COMPLETED: 'accepted', REJECTED: 'declined', EXPIRED: 'expired', CANCELLED: 'cancelled' }

let catalog = null // card id → card, filled at the first use

/**
 * All the cards of the game, by id (downloaded only once).
 * ✅ CONNECTED: GET /public/catalogs (all the pages)
 * @returns {Promise<Object<string, object>>}
 */
async function getCatalog() {
  if (!catalog) {
    const { items } = await allPages('/public/catalogs')
    catalog = Object.fromEntries(items.map((c) => [c.id, cardFromBackend(c)]))
  }
  return catalog
}

/**
 * Turns a backend trade into the page format.
 * @param {object} t - TradeResponse
 * @param {string} myId - id of the logged user
 * @param {Object<string, object>} cards - catalog by id
 * @returns {object}
 */
function proposalFromBackend(t, myId, cards) {
  const iSent = String(t.senderUserId) === String(myId)
  return {
    id: t.id,
    friend: iSent ? { id: t.recipientUserId, name: `@${t.recipientUsername}` } : { id: t.senderUserId, name: `@${t.senderUsername}` },
    offered: cards[t.offeredCardId] ?? { id: t.offeredCardId, name: '?', rarity: RARITY[t.rarity] },
    request: cards[t.requestedCardId] ?? { id: t.requestedCardId, name: '?', rarity: RARITY[t.rarity] },
    expiresOn: t.expiresAt,
    completedOn: t.completedAt ?? null,
    status: STATUSES[t.status] ?? 'expired',
  }
}

/**
 * Everything the Trades page needs.
 * ✅ CONNECTED:
 *   GET /private/trades/eligibility → { tradingUnlocked, completedValidMatches, requiredValidMatches, cooldownActive, nextEligibleAt, canCreateProposal }
 *   GET /private/trades/incoming    → received proposals still open
 *   GET /private/trades/outgoing    → sent proposals still open
 *   GET /private/trades             → all the trades (for the history)
 * Result:
 * {
 *   isLocked: { matches: 7, requests: 10 },               // null if the market is open
 *   paused: { endsOn: "...", withFriend: "@kael" },        // null if not paused
 *   canPropose: true,                                      // false e.g. if you already have an open proposal
 *   received: [proposal], sent: [proposal], history: [proposal]
 * }
 * @returns {Promise<object>}
 */
export async function getTrades() {
  const [rules, incoming, outgoing, all, me, cards] = await Promise.all([
    apiGet('/private/trades/eligibility'),
    apiGet('/private/trades/incoming'),
    apiGet('/private/trades/outgoing'),
    allPages('/private/trades'),
    apiGet('/auth/me'),
    getCatalog(),
  ])
  const toProposal = (t) => proposalFromBackend(t, me.id, cards)
  const history = all.items.filter((t) => t.status !== 'PENDING').map(toProposal)
  // The last completed trade = the one that started the pause
  const lastTrade = history.filter((p) => p.status === 'accepted').sort((a, b) => new Date(b.completedOn) - new Date(a.completedOn))[0]

  return {
    isLocked: rules.tradingUnlocked ? null : { matches: rules.completedValidMatches, requests: rules.requiredValidMatches },
    paused: rules.cooldownActive ? { endsOn: rules.nextEligibleAt, withFriend: lastTrade?.friend.name ?? 'un amico' } : null,
    canPropose: rules.canCreateProposal,
    received: (incoming ?? []).map(toProposal),
    sent: (outgoing ?? []).map(toProposal),
    history,
  }
}

/**
 * How many proposals are waiting for an answer (for the dot in the menu).
 * ✅ CONNECTED: GET /private/trades/incoming
 * @returns {Promise<number>}
 */
export async function countIncomingTrades() {
  return ((await apiGet('/private/trades/incoming')) ?? []).length
}

/**
 * One proposal (for the "Conferma scambio" page).
 * ✅ CONNECTED: GET /private/trades/{id}
 * @param {string|number} id
 * @returns {Promise<object>}
 */
export async function getTrade(id) {
  const [t, me, cards] = await Promise.all([apiGet(`/private/trades/${id}`), apiGet('/auth/me'), getCatalog()])
  return proposalFromBackend(t, me.id, cards)
}

/**
 * YOUR cards that you can offer (from the collection).
 * ⚠️ The starter deck cards are not in the collection, so they cannot be traded.
 * @returns {Promise<object[]>}
 */
export async function getMyTradeCards() {
  const cards = await getAllCards()
  return cards.map((card) => ({ ...card, locked: null }))
}

/**
 * The cards you can ask for: all the game cards with the same rarity.
 * ⚠️ The backend does not show the collection of another player: if the friend
 * does not have the card, the backend refuses the proposal (see sendProposal).
 * @param {string} rarity - e.g. "Rara"
 * @returns {Promise<object[]>}
 */
export async function getCardsToAsk(rarity) {
  const cards = await getCatalog()
  return Object.values(cards).filter((card) => card.rarity === rarity)
}

/**
 * Sends a trade proposal.
 * ✅ CONNECTED: POST /private/trades { recipientId, offeredCardId, requestedCardId }
 * If it fails, the error has "userText": a message for the user (in Italian).
 * @param {{ friendId: string, offeredCardId: number, requestedCardId: number }} data
 * @returns {Promise<object>}
 */
export async function sendProposal({ friendId, offeredCardId, requestedCardId }) {
  try {
    return await apiPost('/private/trades', { recipientId: friendId, offeredCardId, requestedCardId })
  } catch (err) {
    err.userText = err.message ? backendReason(err.message) : 'Non è stato possibile inviare la proposta. Riprova.'
    throw err
  }
}

/**
 * Backend message (English) → short explanation for the user (Italian).
 * @param {string} message
 * @returns {string}
 */
function backendReason(message) {
  const text = message.toLowerCase()
  if (text.includes('friend')) return 'Puoi scambiare solo con i tuoi amici.'
  if (text.includes('own') || text.includes('available') || text.includes('copy')) return 'Uno dei due non ha più una copia libera della carta. Scegli un’altra carta.'
  if (text.includes('active') || text.includes('pending')) return 'Hai già una proposta aperta: aspetta la risposta o annullala.'
  if (text.includes('cooldown')) return 'Gli scambi sono in pausa dopo l’ultimo scambio.'
  return 'Non è stato possibile inviare la proposta. Riprova.'
}

/**
 * Accepts a received trade proposal.
 * ✅ CONNECTED: POST /private/trades/{id}/accept
 * @param {string|number} id
 * @returns {Promise<object>}
 */
export function acceptTrade(id) {
  return apiPost(`/private/trades/${id}/accept`)
}

/**
 * Declines a received trade proposal.
 * ✅ CONNECTED: POST /private/trades/{id}/reject
 * @param {string|number} id
 * @returns {Promise<object>}
 */
export function declineTrade(id) {
  return apiPost(`/private/trades/${id}/reject`)
}

/**
 * Cancels a trade proposal you sent.
 * ✅ CONNECTED: POST /private/trades/{id}/cancel
 * @param {string|number} id
 * @returns {Promise<object>}
 */
export function cancelProposal(id) {
  return apiPost(`/private/trades/${id}/cancel`)
}
