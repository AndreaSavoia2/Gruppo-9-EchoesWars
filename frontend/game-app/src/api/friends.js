import { apiDelete, apiGet, apiPost } from './client'

// ⚠️ The backend has no list of friends yet (only the requests WAITING for an answer).
// Proposed endpoint (see docs/api-status.md):
//   GET /private/friendships → [{ friendshipId, friendUserId, friendUsername, friendsSince }]
// When it exists, set FRIEND_LIST_READY = true: the Friends page will show the list by itself.
// Until then we do not call it (a missing endpoint would write an error in the browser console).
const FRIEND_LIST_READY = false

/**
 * The list of your friends (accepted friendships).
 * @returns {Promise<{ id: number, userId: string, name: string, friendsSince: string }[]|null>}
 *   null = the backend has no list yet → the page shows "coming soon"
 */
export async function getFriendList() {
  if (!FRIEND_LIST_READY) return null
  const friendships = (await apiGet('/private/friendships')) ?? []
  return friendships.map((f) => ({
    id: f.friendshipId, // used to remove the friend: DELETE /private/friendships/{id}
    userId: f.friendUserId,
    name: `@${f.friendUsername}`,
    friendsSince: f.friendsSince,
  }))
}

/**
 * Sends a friend request.
 * ✅ CONNECTED: POST /private/friendships/requests/{username}
 * If the name does not exist the backend answers with an error.
 * @param {string} name - e.g. "@aurora_eco" (the @ is removed)
 * @returns {Promise<object>}
 */
export function addFriend(name) {
  const username = name.replace(/^@/, '')
  return apiPost(`/private/friendships/requests/${encodeURIComponent(username)}`)
}

/**
 * Searches users by name (for suggestions while typing).
 * ✅ CONNECTED: GET /private/users?username=... → [{ id, username }]
 * @param {string} text
 * @returns {Promise<{ id: string, name: string }[]>}
 */
export async function searchUsers(text) {
  const users = await apiGet(`/private/users?username=${encodeURIComponent(text.replace(/^@/, ''))}`)
  return (users ?? []).map((u) => ({ id: u.id, name: `@${u.username}` }))
}

/**
 * Removes a friend.
 * ✅ CONNECTED: DELETE /private/friendships/{friendshipId}
 * ⚠️ Today the backend CORS does not allow DELETE from the browser.
 * @param {string|number} id - id of the friendship
 * @returns {Promise<object>}
 */
export function removeFriend(id) {
  return apiDelete(`/private/friendships/${id}`)
}
