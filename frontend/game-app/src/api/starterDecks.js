import { apiGet, apiPost } from './client'
import { cardFromBackend } from './backend'

// 🎁 Starter decks: a new player has no cards and no decks.
// At the first login they choose one of the 3 official decks (Aethyra, Nyxaris, Varkhun)
// and the backend creates it in their deck list (deckType "STARTER": it cannot be edited or deleted).

/**
 * The 3 starter decks you can choose.
 * ✅ CONNECTED: GET /private/starter-decks
 *   → [{ code: "AETHYRA", name, totalCards, totalCost, factions: [{ nameIt }], cards: [CardResponse] }]
 * @returns {Promise<{ code: string, name: string, echoes: string[], points: number, cards: object[] }[]>}
 */
export async function getStarterDecks() {
  const decks = (await apiGet('/private/starter-decks')) ?? []
  return decks.map((d) => ({
    code: d.code,
    name: d.name,
    echoes: (d.factions ?? []).map((f) => f.nameIt),
    points: d.totalCost,
    // The strongest cards first: they are the ones shown as a preview
    cards: (d.cards ?? []).map(cardFromBackend).sort((a, b) => b.atk + b.def - (a.atk + a.def)),
  }))
}

/**
 * Chooses a starter deck: the backend adds it to your decks. It can be done only once.
 * ✅ CONNECTED: POST /private/starter-decks/{code}/select
 * @param {string} code - e.g. "AETHYRA"
 * @returns {Promise<object>} the deck created
 */
export function chooseStarterDeck(code) {
  return apiPost(`/private/starter-decks/${code}/select`)
}
