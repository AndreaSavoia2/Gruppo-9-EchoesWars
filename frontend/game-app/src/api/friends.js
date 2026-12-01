import { apiDelete, apiGet, apiPost } from './client'

/**
 * ⚠️ NOT IN THE BACKEND YET: the list of your friends.
 * Until it exists we do not call the backend and return null: the page shows "coming soon".
 * When it arrives: return apiGet('/private/friendships') mapped to [ { "id": 3, "name": "@lyra_eco" } ]
 * @returns {Promise<object[]|null>}
 */
export async function getFriendList() {
  return null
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
