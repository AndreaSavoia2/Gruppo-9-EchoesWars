import { apiGet, apiPost } from './client'

// ⚔️ Challenges between friends.
//
// How a challenge works with the backend:
//   1. POST /challenges { challengedUserId, deckId }   → the challenge is sent (status PENDING)
//   2. the friend sees it in /challenges/received and accepts with their deck → status ACCEPTED + matchId
//   3. GET /matches/{matchId}                          → result and replay (as a random match)
// You can challenge only your FRIENDS (accepted friendship), otherwise the backend answers with an error.

// Backend status → status used by the pages
const STATUSES = { PENDING: 'pending', ACCEPTED: 'accepted', REJECTED: 'declined', EXPIRED: 'expired', CANCELLED: 'cancelled' }

/**
 * Sends a challenge to a friend with the chosen deck.
 * ✅ CONNECTED: POST /challenges { challengedUserId, deckId } → ChallengeResponse
 * If it fails, the error has "userText": a message for the user (in Italian).
 * @param {string} userId - id (UUID) of the friend
 * @param {string|number} deckId
 * @returns {Promise<{ id: number }>}
 */
export async function sendChallenge(userId, deckId) {
  try {
    return await apiPost('/challenges', { challengedUserId: userId, deckId: Number(deckId) })
  } catch (err) {
    if (err.status === 403 || err.status === 404) err.userText = 'Puoi sfidare solo i tuoi amici: mandagli prima una richiesta di amicizia.'
    if (err.status === 409) err.userText = 'C’è già una sfida o una partita in corso. Riprova tra poco.'
    throw err
  }
}

/**
 * Status of a challenge, in the page format.
 * ✅ CONNECTED: GET /challenges/{id} (+ GET /auth/me to know which side I am)
 * Page format:
 * { id, status: "pending" | "accepted" | "declined" | "expired" | "cancelled",
 *   friend: { id, name: "@kael" }, expiresOn, matchId }
 * @param {string|number} id
 * @returns {Promise<object>}
 */
export async function getChallenge(id) {
  const [c, me] = await Promise.all([apiGet(`/challenges/${id}`), apiGet('/auth/me')])
  const iAmChallenger = String(c.challengerUserId) === String(me.id)
  return {
    id: c.id,
    status: STATUSES[c.status] ?? 'expired',
    friend: iAmChallenger
      ? { id: c.challengedUserId, name: `@${c.challengedUsername}` }
      : { id: c.challengerUserId, name: `@${c.challengerUsername}` },
    expiresOn: c.expiresAt ?? null,
    matchId: c.matchId ?? null,
  }
}

/**
 * Cancels a challenge you sent (only while it is pending).
 * ✅ CONNECTED: POST /challenges/{id}/cancel
 * @param {string|number} id
 * @returns {Promise<object>}
 */
export function cancelChallenge(id) {
  return apiPost(`/challenges/${id}/cancel`)
}

/**
 * The challenges you received and still have to answer, in the format of the Requests page.
 * ✅ CONNECTED: GET /challenges/received
 * @returns {Promise<{ id: number, kind: 'challenge', from: { name: string }, receivedOn: string }[]>}
 */
export async function getReceivedChallenges() {
  const received = (await apiGet('/challenges/received')) ?? []
  return received
    .filter((c) => c.status === 'PENDING')
    .map((c) => ({ id: c.id, kind: 'challenge', from: { name: `@${c.challengerUsername}` }, receivedOn: c.createdAt }))
}

/**
 * Accepts a challenge with your deck: the match starts.
 * ✅ CONNECTED: POST /challenges/{id}/accept { deckId } → ChallengeResponse with matchId
 * @param {string|number} id
 * @param {string|number} deckId
 * @returns {Promise<{ matchId: number }>}
 */
export function acceptChallenge(id, deckId) {
  return apiPost(`/challenges/${id}/accept`, { deckId: Number(deckId) })
}

/**
 * Declines a challenge.
 * ✅ CONNECTED: POST /challenges/{id}/reject
 * @param {string|number} id
 * @returns {Promise<object>}
 */
export function rejectChallenge(id) {
  return apiPost(`/challenges/${id}/reject`)
}
