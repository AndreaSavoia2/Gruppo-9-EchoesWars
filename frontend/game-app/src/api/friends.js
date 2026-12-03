import { apiDelete, apiGet, apiPost } from './client'

// Removing a friend needs the id of the FRIENDSHIP (DELETE /private/friendships/{friendshipId}),
// but the friend list only gives the id of the USER. Also, the backend CORS does not allow DELETE.
// Until both are possible the Friends page hides the "remove" button.
export const CAN_REMOVE_FRIEND = false

/**
 * The list of your friends (accepted friendships), the newest first.
 * CONNECTED: GET /private/friendships → [{ id, username }]
 * @returns {Promise<{ id: string, name: string }[]>}
 */
export async function getFriendList() {
  const friends = (await apiGet('/private/friendships')) ?? []
  return friends.map((f) => ({ id: f.id, name: `@${f.username}` }))
}

/**
 * Sends a friend request.
 * CONNECTED: POST /private/friendships/requests/{username}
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
 * CONNECTED: GET /private/users?username=... → [{ id, username }]
 * @param {string} text
 * @returns {Promise<{ id: string, name: string }[]>}
 */
export async function searchUsers(text) {
  const users = await apiGet(`/private/users?username=${encodeURIComponent(text.replace(/^@/, ''))}`)
  return (users ?? []).map((u) => ({ id: u.id, name: `@${u.username}` }))
}

/**
 * Removes a friend.
 * DELETE /private/friendships/{friendshipId} (not usable yet: see CAN_REMOVE_FRIEND)
 * @param {string|number} id - id of the friendship
 * @returns {Promise<object>}
 */
export function removeFriend(id) {
  return apiDelete(`/private/friendships/${id}`)
}
