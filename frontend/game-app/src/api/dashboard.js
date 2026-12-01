import { getPacks } from './packs'
import { getRequests } from './requests'
import { getMatchHistory, getTrials } from './progress'

/**
 * The Home data, built from the backend endpoints (there is no single /dashboard endpoint):
 *   ✅ new requests          ← GET /private/friendships/requests/received
 *   ✅ guaranteed legendary  ← GET /private/packs/purchases/unopened (+ progress)
 *   ✅ recent matches        ← GET /matches/completed (the last 3)
 *   ✅ Echo Trials           ← GET /private/missions (3 not completed yet)
 * If one of them does not answer, its box shows "Presto disponibile" and the rest of the Home still works.
 *
 * Result:
 * {
 *   newRequests: 2,
 *   legendary: { packs: 7, total: 10 },
 *   recentMatches: [{ id, outcome: "victory", opponent: "Con il mazzo Aethyra", detail: "Oggi, 21:30" }],
 *   trials: { completedCount: 3, totals: 12, highlighted: [{ id, title, reward, progress, total }] }
 * }
 *
 * @returns {Promise<object>}
 */
export async function getDashboard() {
  const [requests, packs, matches, trials] = await Promise.allSettled([getRequests(), getPacks(), getMatchHistory(), getTrials()])
  // allSettled: every call is waited for, even if one of them fails
  const value = (result) => (result.status === 'fulfilled' ? result.value : null)

  return {
    newRequests: value(requests)?.length ?? 0,
    legendary: value(packs)?.legendary ?? null,
    recentMatches: value(matches)?.slice(0, 3) ?? null,
    trials: value(trials)
      ? { ...value(trials), highlighted: value(trials).trials.filter((t) => !t.claimed).slice(0, 3) }
      : null,
  }
}
