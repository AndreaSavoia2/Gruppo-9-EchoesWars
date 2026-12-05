import { apiGet } from './client'
import { chosenLanguage } from '../utils/language'

// "Translators" from the Spring backend format to the format used by the pages.
// This way, if the backend renames a field, it only needs fixing HERE.

/** Rarity by level (backend "tiers" table: 1 Common, 2 Rare, 3 Legendary). */
export const RARITY_BY_LEVEL = { 1: 'Comune', 2: 'Rara', 3: 'Leggendaria' }

/** Echo ids in the backend ("factions" table). Needed to create a deck. */
export const ECHO_IDS = { Dominio: 1, Sapienza: 2, Oblio: 3, Inganno: 4 }

/** Italian names used by the backend (needed for the filters). */
export const ECHO_NAMES = ['Dominio', 'Sapienza', 'Oblio', 'Inganno']
export const SCHOOL_NAMES = ['Guerriero', 'Mago', 'Ladro']
export const RARITY_NAMES = ['Comune', 'Rara', 'Leggendaria']

/**
 * Turns a backend card (CardResponse) into the page format.
 * @param {object} c - card as it comes from the backend
 * @returns {object} card ready for <GameCard> and for the pages
 */
export function cardFromBackend(c) {
  // Texts in the chosen language (the backend sends Italian and English).
  // echo, school, rarity and ability stay in Italian: they are used by filters and colours,
  // the pages translate them on screen with label().
  const english = chosenLanguage().code === 'en'
  const pick = (it, en) => (english ? (en ?? it) : it)
  return {
    id: c.id,
    code: c.code,
    name: pick(c.nameIt, c.nameEn),
    description: pick(c.descriptionIt, c.descriptionEn),
    atk: c.attack,
    def: c.defense,
    cost: c.cost,
    points: c.cost, // in a deck, "points" are the sum of the costs (max 98)
    echo: c.echoesNameIt,
    school: c.schoolNameIt,
    rarity: RARITY_BY_LEVEL[c.tierLevel] ?? 'Comune',
    amount: c.quantity ?? 0,
    // Images: links sent by the backend (the card is drawn in layers, see GameCard.jsx)
    illustration: c.illustrationUrl ?? c.artUrl ?? null, // null → placeholder
    frame: c.frameUrl ?? c.frameImageUrl ?? null, // frame of the rarity
    frameMask: c.frameMaskUrl ?? null, // parts of the frame to colour with the Echo colour
    echoColor: c.echoesColor ?? null, // e.g. "#1765B5"
    echoIcon: c.echoesIconMobileUrl ?? null,
    schoolIcon: c.schoolIconMobileUrl ?? null,
    // Effect of the card (name + rule text), null if the card has no effect
    effect: c.effectNameIt ? { name: pick(c.effectNameIt, c.effectNameEn), text: pick(c.effectDescriptionIt, c.effectDescriptionEn) ?? '' } : null,
    ability: c.effectNameIt ?? null, // used by the "Abilità" filter
  }
}

/**
 * Downloads ALL the pages of a paginated backend list and joins them.
 * The backend answers { content, totalPages, totalElements, currentPage }
 * and gives at most 10 items per page.
 * @param {string} path - e.g. "/private/collections"
 * @param {string} [order] - sorting parameters, e.g. "sortBy=card.id&direction=ASC"
 * @returns {Promise<{ items: object[], total: number }>}
 */
export async function allPages(path, order = '') {
  const items = []
  let page = 0
  let pageCount = 1
  let total = 0
  // At most 100 pages (= 1000 items): a safety brake
  while (page < pageCount && page < 100) {
    const data = await apiGet(`${path}?pageNumber=${page}&pageSize=10${order ? `&${order}` : ''}`)
    items.push(...(data?.content ?? []))
    pageCount = data?.totalPages ?? 0
    total = data?.totalElements ?? items.length
    page++
  }
  return { items, total }
}
