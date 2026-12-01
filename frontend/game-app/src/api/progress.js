import { apiGet } from './client'
import { capitalize, readableDate } from '../utils/text'

/**
 * Echo Trials (missions), in the format of the Trials page.
 * ✅ CONNECTED: GET /private/missions
 *   → [{ id, code, nameIt, descriptionIt, rewardCredits, progress, targetProgress, completed }]
 * The backend gives the credits by itself when a mission is completed: there is nothing to "claim".
 * @returns {Promise<{ completedCount: number, totals: number, creditsGained: number, totalCredits: number, trials: object[] }>}
 */
export async function getTrials() {
  const missions = (await apiGet('/private/missions')) ?? []
  const trials = missions.map((m) => ({
    id: m.id,
    title: m.nameIt,
    description: m.descriptionIt,
    reward: `${m.rewardCredits} crediti`,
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
 * ✅ CONNECTED: GET /matches/completed → [{ id, endedAt, result, outcome: "WIN" | "LOSS" | "DRAW", deckName }]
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
      opponent: `Con il mazzo ${capitalize(m.deckName)}`,
      detail: readableDate(m.endedAt),
    }))
    .filter((m) => !outcome || m.outcome === outcome)
}

/**
 * Consecutive logins.
 * ⚠️ NOT IN THE BACKEND YET: until it exists we do not call it and return null (the page shows "coming soon").
 * Expected response: { "day": 12, "total": 30,
 *   "rewards": [ { "day": 5, "name": "Avatar", "unlocked": true }, { "day": 15, "name": "Cover per carte", "unlocked": false } ] }
 * @returns {Promise<object|null>}
 */
export async function getLogins() {
  return null
}
