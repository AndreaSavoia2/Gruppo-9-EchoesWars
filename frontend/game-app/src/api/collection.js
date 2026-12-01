import { apiPost } from './client'
import { ECHO_NAMES, RARITY_NAMES, SCHOOL_NAMES, cardFromBackend, allPages } from './backend'
import { EFFECTS } from '../data/cards'

// Conversion rules of the backend: how many copies are converted at a time and how many credits they give
const COPIES_PER_CONVERSION = 10
const CONVERSION_CREDITS = { Comune: 5, Rara: 10, Leggendaria: 300 }

/**
 * All the owned cards, already in the page format.
 * ✅ CONNECTED: GET /private/collections (10 per page: we download them all)
 * @returns {Promise<object[]>}
 */
export async function getAllCards() {
  const { items } = await allPages('/private/collections', 'sortBy=card.id&direction=ASC')
  return items.map(cardFromBackend)
}

/**
 * The collection cards with the filters applied.
 * ⚠️ The backend has no filters yet: we apply them here in the browser.
 * @param {{ school: string[], echo: string[], rarity: string[], ability: string[] }} filters
 * @returns {Promise<{ total: number, foundCards: number, cardList: object[] }>}
 */
export async function getCollection(filters) {
  const all = await getAllCards()
  // An empty filter = "everything". Otherwise the card value must be among the chosen ones.
  const pass = (values, value) => values.length === 0 || values.includes(value)
  const cardList = all.filter(
    (card) =>
      pass(filters.school, card.school) &&
      pass(filters.echo, card.echo) &&
      pass(filters.rarity, card.rarity) &&
      pass(filters.ability, card.ability),
  )
  return { total: all.length, foundCards: cardList.length, cardList }
}

/**
 * The possible values for each filter (they are fixed, as in the backend database).
 * "ability" = the effect names of the game (same names as the backend).
 * @returns {Promise<{ school: string[], echo: string[], rarity: string[], ability: string[] }>}
 */
export async function getCollectionFilters() {
  const ability = Object.values(EFFECTS).map(([name]) => name).sort((a, b) => a.localeCompare(b, 'it'))
  return { school: SCHOOL_NAMES, echo: ECHO_NAMES, rarity: RARITY_NAMES, ability }
}

/**
 * All the data of ONE collection card.
 * ⚠️ The backend has no "GET card by id" yet: we look for it in the collection.
 * @param {string|number} id
 * @returns {Promise<object>}
 */
export async function getCard(id) {
  const card = (await getAllCards()).find((c) => String(c.id) === String(id))
  if (!card) {
    const error = new Error(`Carta ${id} non trovata nella collezione`)
    error.kind = 'request'
    error.status = 404
    throw error
  }
  return {
    ...card,
    // ⚠️ The backend does not send yet how many copies are in the decks
    copiesInDecks: 0,
    // Same rules as the backend (CardConversionService): 10 copies → credits by rarity.
    // null = not enough copies: the page hides the "Converti" button.
    conversion: card.amount >= COPIES_PER_CONVERSION ? { copies: COPIES_PER_CONVERSION, credits: CONVERSION_CREDITS[card.rarity] ?? 0 } : null,
  }
}

/**
 * Converts the duplicates of a card into credits.
 * ✅ CONNECTED: POST /private/collections/cards/{id}/convert
 *   → { cardId, convertedQuantity, creditsEarned, remainingQuantity, creditBalance }
 * @param {string|number} id - id of the card
 * @returns {Promise<{ creditsAdded: number, amount: number }>} credits earned and copies left
 */
export async function convertCopies(id) {
  const result = await apiPost(`/private/collections/cards/${id}/convert`)
  return { creditsAdded: result.creditsEarned, amount: result.remainingQuantity }
}
