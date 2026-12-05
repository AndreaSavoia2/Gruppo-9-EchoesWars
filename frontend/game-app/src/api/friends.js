import { apiDelete, apiGet, apiPost } from './client'

/**
 * The list of your friends (accepted friendships), the newest first.
 * CONNECTED: GET /private/friendships → [{ id, username, friendshipId }]
 * id is the id of the friend (used by challenges and trades),
 * friendshipId is the id of the friendship (used to remove the friend).
 * @returns {Promise<{ id: string, name: string, friendshipId: number }[]>}
 */
export async function getFriendList() {
  const friends = (await apiGet('/private/friendships')) ?? []
  return friends.map((f) => ({ id: f.id, name: `@${f.username}`, friendshipId: f.friendshipId }))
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
 * Removes a friend.
 * CONNECTED: DELETE /private/friendships/{friendshipId}
 * @param {string|number} id - id of the friendship
 * @returns {Promise<object>}
 */
export function removeFriend(id) {
  return apiDelete(`/private/friendships/${id}`)
}
