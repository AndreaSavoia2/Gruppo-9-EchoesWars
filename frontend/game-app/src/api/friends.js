import { apiDelete, apiGet, apiPost } from './client'

/**
 * The list of your friends (accepted friendships), the newest first.
 * CONNECTED: GET /private/friendships → [{ id, username }]
 * The backend does not send the id of the friendship yet: friendshipId is null until it does.
 * @returns {Promise<{ id: string, name: string, friendshipId: number|null }[]>}
 */
export async function getFriendList() {
  const friends = (await apiGet('/private/friendships')) ?? []
  return friends.map((f) => ({ id: f.id, name: `@${f.username}`, friendshipId: f.friendshipId ?? null }))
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
 * DELETE /private/friendships/{friendshipId}
 * The friend list does not give the friendshipId yet: the page sends the user id instead.
 * @param {string|number} id - id of the friendship
 * @returns {Promise<object>}
 */
export function removeFriend(id) {
  return apiDelete(`/private/friendships/${id}`)
}
