import { apiGet, apiPost } from './client'
import { RARITY_BY_LEVEL, cardFromBackend } from './backend'

/**
 * Packs to open and progress towards the guaranteed legendary.
 * CONNECTED:
 *   GET /private/packs/purchases/unopened                       → [{ purchaseId, ... }]
 *   GET /private/packs/purchases/{id}/legendary-guarantee-progress
 *       → { cycleLength, completedOpeningsInCurrentCycle, openingsUntilGuaranteedLegendary, ... }
 * @returns {Promise<{ availableItems: number, purchases: object[], legendary: { packs: number, total: number } }>}
 */
export async function getPacks() {
  const purchases = (await apiGet('/private/packs/purchases/unopened')) ?? []
  let legendary = { packs: 0, total: 10 }
  if (purchases.length > 0) {
    try {
      const p = await apiGet(`/private/packs/purchases/${purchases[0].purchaseId}/legendary-guarantee-progress`)
      legendary = { packs: p.completedOpeningsInCurrentCycle, total: p.cycleLength }
    } catch {
      // if the progress does not arrive, we still show the packs
    }
  }
  return { availableItems: purchases.length, purchases, legendary }
}

/**
 * Opens one or more packs (one at a time, starting from the oldest).
 * Every pack keeps its own cards: in the animation the player tears them open one by one.
 * CONNECTED: POST /private/packs/purchases/{purchaseId}/open → { cards: [CardResponse], ... }
 * @param {number} amount - how many packs to open
 * @returns {Promise<{ packs: { cardList: object[], summary: string }[], cardList: object[], summary: string }>}
 *   packs = the cards of each pack; cardList and summary = all the cards together
 */
export async function openPacks(amount) {
  const { purchases } = await getPacks()
  const toOpen = purchases.slice(0, amount)
  const packs = []
  for (const purchase of toOpen) {
    const opening = await apiPost(`/private/packs/purchases/${purchase.purchaseId}/open`)
    const cardList = (opening?.cards ?? []).map(cardFromBackend)
    packs.push({ cardList, summary: summary(cardList) })
  }
  const cardList = packs.flatMap((pack) => pack.cardList)
  return { packs, cardList, summary: summary(cardList) }
}

/**
 * Sentence like "3 comuni, 1 rara e 1 leggendaria." (3 common, 1 rare and 1 legendary)
 * @param {object[]} cardList
 * @returns {string}
 */
function summary(cardList) {
  const names = { Comune: ['comune', 'comuni'], Rara: ['rara', 'rare'], Leggendaria: ['leggendaria', 'leggendarie'] }
  const parts = Object.values(RARITY_BY_LEVEL)
    .map((r) => [r, cardList.filter((c) => c.rarity === r).length])
    .filter(([, n]) => n > 0)
    .map(([r, n]) => `${n} ${names[r][n === 1 ? 0 : 1]}`)
  if (parts.length === 0) return ''
  return parts.length === 1 ? `${parts[0]}.` : `${parts.slice(0, -1).join(', ')} e ${parts.at(-1)}.`
}
