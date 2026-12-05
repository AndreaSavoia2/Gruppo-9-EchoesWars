import { apiGet } from './client'
import { capitalize, readableDate } from '../utils/text'
import { translate } from '../i18n/translate'
import { chosenLanguage } from '../utils/language'

// The backend sends the missions in Italian and English: we use the chosen language
const english = () => chosenLanguage().code === 'en'

/**
 * Echo Trials (missions), in the format of the Trials page.
 * CONNECTED: GET /private/missions
 *   → [{ id, code, nameIt, descriptionIt, rewardCredits, progress, targetProgress, completed }]
 * The backend gives the credits by itself when a mission is completed: there is nothing to "claim".
 * @returns {Promise<{ completedCount: number, totals: number, creditsGained: number, totalCredits: number, trials: object[] }>}
 */
export async function getTrials() {
  const missions = (await apiGet('/private/missions')) ?? []
  const trials = missions.map((m) => ({
    id: m.id,
    title: english() ? m.nameEn ?? m.nameIt : m.nameIt,
    description: english() ? m.descriptionEn ?? m.descriptionIt : m.descriptionIt,
    reward: translate('api.credits', { count: m.rewardCredits }),
    progress: Math.min(m.progress, m.targetProgress),
    total: m.targetProgress,
    claimed: m.completed, // completed = the credits are already in the wallet
  }))
  const done = missions.filter((m) => m.completed)
  return {
    completedCount: done.length,
    totals: missions.length,
    creditsGained: done.reduce((sum, m) => sum + m.rewardCredits, 0),
    totalCredits: missions.reduce((sum, m) => sum + m.rewardCredits, 0),
    trials,
  }
}

// "WIN" / "LOSS" / "DRAW" of the backend → outcome used by the pages
const OUTCOMES = { WIN: 'victory', LOSS: 'defeat', DRAW: 'draw' }

/**
 * Match history (newest first).
 * CONNECTED: GET /matches/completed → [{ id, endedAt, result, outcome: "WIN" | "LOSS" | "DRAW", deckName }]
 * @param {'victory'|'defeat'|'draw'|null} [outcome] - only the matches with this outcome (null = all)
 * @returns {Promise<{ id: number, outcome: string, opponent: string, detail: string }[]>}
 */
export async function getMatchHistory(outcome = null) {
  const matches = (await apiGet('/matches/completed')) ?? []
  return matches
    .map((m) => ({
      id: m.id,
      outcome: OUTCOMES[m.outcome] ?? 'draw',
      // The list has no opponent name: we show the deck used (texts in Italian, shown to the user)
      opponent: translate('api.withDeck', { deck: capitalize(m.deckName) }),
      detail: readableDate(m.endedAt),
    }))
    .filter((m) => !outcome || m.outcome === outcome)
}
