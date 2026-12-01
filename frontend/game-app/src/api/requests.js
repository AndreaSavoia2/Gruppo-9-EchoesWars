import { apiGet, apiPost } from './client'
import { getReceivedChallenges } from './challenges'

/**
 * Received requests: friendships + challenges, the newest first.
 * ✅ CONNECTED: GET /private/friendships/requests/received → [{ id, requesterUsername, status, requestedAt, ... }]
 *              GET /challenges/received (see challenges.js)
 * Returns: [ { "id": 5, "kind": "friendship" | "challenge", "from": { "name": "@kael" }, "receivedOn": "2026-11-22T21:28:00" } ]
 * @returns {Promise<object[]>}
 */
export async function getRequests() {
  const [received, challenges] = await Promise.all([
    apiGet('/private/friendships/requests/received'),
    // If the challenges do not answer, we still show the friend requests
    getReceivedChallenges().catch(() => []),
  ])
  const friendships = (received ?? [])
    .filter((r) => r.status === 'PENDING')
    .map((r) => ({
      id: r.id,
      kind: 'friendship',
      from: { name: `@${r.requesterUsername}` },
      receivedOn: r.requestedAt,
    }))
  return [...friendships, ...challenges].sort((a, b) => new Date(b.receivedOn) - new Date(a.receivedOn))
}

/**
 * Accepts a friend request.
 * ✅ CONNECTED: POST /private/friendships/requests/{id}/accept
 * @param {number} id - id of the friendship request
 * @returns {Promise<object>}
 */
export function acceptFriendRequest(id) {
  return apiPost(`/private/friendships/requests/${id}/accept`)
}

/**
 * Declines a friend request.
 * ✅ CONNECTED: POST /private/friendships/requests/{id}/reject
 * @param {number} id - id of the friendship request
 * @returns {Promise<object>}
 */
export function declineFriendRequest(id) {
  return apiPost(`/private/friendships/requests/${id}/reject`)
}
