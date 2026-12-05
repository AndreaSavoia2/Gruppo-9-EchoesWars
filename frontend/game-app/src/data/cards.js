import { translate, translateValue } from '../i18n/translate'
// Everything needed to DRAW a card (frame + illustration + texts).
// Based on the shared "card.html" file. The sizes are in "card points":
// the card is 750 × 1050 points, whatever its size on the screen.

// The backend can send the names as English codes ("DOMINION") or in Italian:
// these dictionaries always translate them into Italian (the value used inside the app;
// it is translated into the chosen language only when shown).
export const ECHOES = { DOMINION: 'Dominio', WISDOM: 'Sapienza', OBLIVION: 'Oblio', DECEPTION: 'Inganno' }
export const SCHOOLS = { WARRIOR: 'Guerrieri', MAGE: 'Maghi', ROGUE: 'Furfanti' }
export const RARITY = { COMMON: 'Comune', RARE: 'Rara', LEGENDARY: 'Leggendaria' }

// The effects: name + explanation (rule texts). The keys are the engine codes (backend/engine CardEffect).
export const EFFECTS = {
  PIERCING: ['Perforante', 'I suoi attacchi ignorano le riduzioni dirette ai danni, come Resistenza, ma non ignorano DEF o Protezione.'],
  ANALYSIS: ['Analisi', 'Contro un avversario con ATK base stampato maggiore del proprio, ottiene 1 punto di Protezione una sola volta per quell’avversario. La Protezione dura fino al consumo o alla fine dell’incontro.'],
  CURSE: ['Maledizione', 'Quando entra in campo, riduce di 2 la DEF residua della carta avversaria già in campo, fino a un minimo di 1. Non distrugge la carta né danneggia i PV; ignora la Protezione senza consumarla.'],
  BERSERKER: ['Berserker', 'Dal secondo round in campo, all’inizio del round perde 1 DEF residua per ottenere +2 ATK, fino a un massimo di +4 ATK. Non riduce la DEF sotto 1; se non può pagare la DEF, non ottiene il bonus.'],
  DRAIN: ['Drenaggio', 'Quando sconfigge una carta avversaria e sopravvive alla risoluzione completa, l’avversario scarta la carta in cima al proprio mazzo. Non si attiva se la carta è distrutta da Riflesso.'],
  // The engine has more effects: for these we only know the name for now (the rule text will come from the backend)
  AMBUSH: ['Imboscata', ''],
  ARCANE_PREPARATION: ['Preparazione Arcana', ''],
  ASSAULT: ['Assalto', ''],
  CONDEMNATION: ['Condanna', ''],
  DISCIPLINE: ['Disciplina', ''],
  DUELIST: ['Duellante', ''],
  FURY: ['Furia', ''],
  GUARDIAN: ['Guardiano', ''],
  HEALING: ['Guarigione', ''],
  MEMORY: ['Memoria', ''],
  OPPORTUNIST: ['Opportunista', ''],
  REFLECT: ['Riflesso', ''],
  RESISTANCE: ['Resistenza', ''],
  SABOTAGE: ['Sabotaggio', ''],
  SACRIFICE: ['Sacrificio', ''],
}

// The "zones" of the card frame, in card points (the card is 750 × 1050).
// The backend has 3 frames (COMMON, RARE, LEGENDARY) with the same layout, so one set of zones is enough.
//   name:      [x0, y0, x1, y1]  name plate at the top
//   text:      [x0, y0, x1, y1]  parchment with description/effect
//   art:       [x0, yStart, x1]  window of the illustration
//   artBottom: y where the illustration ends
export const CARD_ZONES = { name: [180, 43, 650, 105], text: [54, 726, 698, 928], art: [44, 118, 706], artBottom: 630 }

// Translates a value with the dictionary (if it is already in Italian it leaves it as it is)
const fromDictionary = (dictionary, value) => dictionary[value] ?? value

/**
 * Prepares the card data in a single format: echo, school and rarity in Italian,
 * the effect (when it arrives as a code) already in the chosen language.
 * Example: { echo: "DOMINION", school: "WARRIOR" } → { echo: "Dominio", school: "Guerrieri" }
 * @param {object} card
 * @returns {object}
 */
export function normalizeCard(card) {
  const effect = card.effect ? EFFECTS[card.effect] : null
  return {
    ...card,
    echo: fromDictionary(ECHOES, card.echo),
    school: fromDictionary(SCHOOLS, card.school),
    rarity: fromDictionary(RARITY, card.rarity),
    // effect: the backend can send the code ("PIERCING") or already { name, text }
    effect: effect ? { name: translateValue(effect[0]), text: effect[1] && translate(`effectText.${card.effect}`) } : card.effect ?? null,
  }
}
