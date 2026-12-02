import { clearToken } from './token'
import { chosenLanguage } from '../utils/language'
import { apiGet, apiPost, apiPut } from './client'
import { allPages } from './backend'

/**
 * Profile data.
 * ✅ CONNECTED: GET /auth/me → { username, email, ... }
 * The statistics are counted here, from data the backend already gives:
 *   matches   = completed matches        ← GET /matches/completed
 *   wins      = the ones with outcome WIN
 *   cardCount = different cards you own  ← GET /private/collections (all the pages)
 *               + the cards of the starter deck (they are not in the collection)
 * If one of these calls fails we show "–" only for that number.
 * ⚠️ Still missing in the backend: language and consecutive logins.
 * @returns {Promise<object>}
 */
export async function getProfile() {
  const [me, matches, cards, decks] = await Promise.all([
    apiGet('/auth/me'),
    apiGet('/matches/completed').catch(() => null),
    allPages('/private/collections').catch(() => null),
    apiGet('/private/decks').catch(() => null),
  ])

  // Cards of the starter deck: only its detail has the list of cards
  const starter = (decks ?? []).find((d) => d.deckType === 'STARTER')
  const starterCards = starter ? ((await apiGet(`/private/decks/${starter.id}`).catch(() => null))?.cards ?? []) : []

  // A Set keeps every card id only once (a card in both places is counted once)
  const owned = new Set([...(cards?.items ?? []).map((c) => c.id), ...starterCards.map((c) => c.id)])

  return {
    name: `@${me.username}`,
    email: me.email,
    matches: matches ? matches.length : '–',
    wins: matches ? matches.filter((m) => m.outcome === 'WIN').length : '–',
    cardCount: cards ? owned.size : '–',
    language: chosenLanguage().name, // ⚠️ saved only in the browser: the backend has no language yet
    logins: null,
  }
}

/**
 * ⚠️ NOT IN THE BACKEND YET: the list of avatars.
 * Expected response: [ { "id": 3, "name": "Libro", "image": "https://...",
 *                        "available": true, "unlock": null, "inUse": true } ]
 * @returns {Promise<object[]>}
 */
export function getAvatar() {
  return apiGet('/profile/avatar')
}

/**
 * Chooses the avatar.
 * ✅ CONNECTED: PUT /auth/me/selected-avatar { avatarId }
 * ⚠️ Today the backend CORS only allows GET and POST: until it adds PUT,
 *    the browser blocks this request.
 * @param {number} avatarId
 * @returns {Promise<object>}
 */
export function saveAvatar(avatarId) {
  return apiPut('/auth/me/selected-avatar', { avatarId })
}

/**
 * Logs out of the account.
 * ✅ CONNECTED: POST /auth/logout → the backend closes the session and deletes the refresh cookie.
 * Then we "throw away the wristband": we delete the token from the browser.
 * Even if the backend does not answer, the token is deleted anyway.
 * @returns {Promise<void>}
 */
export async function exit() {
  try {
    await apiPost('/auth/logout')
  } catch {
    // nothing to do: we log out anyway
  } finally {
    clearToken()
  }
}

/**
 * Changes the password.
 * ✅ CONNECTED: POST /auth/change-password { currentPassword, newPassword }
 * After the change the backend closes ALL the sessions: the user has to log in again.
 * Errors: 401 = wrong current password · 400 = new password not valid
 *         (fewer than 12 characters, or the same as the current one)
 * @param {string} current - the password in use now
 * @param {string} newPassword - the new password (at least 12 characters)
 * @returns {Promise<null>}
 */
export function changePassword(current, newPassword) {
  return apiPost('/auth/change-password', { currentPassword: current, newPassword })
}

/**
 * Account data for the "Modifica dati" page.
 * ✅ CONNECTED: GET /auth/me → { id, username, email, role, ... }
 * ⚠️ The backend has no endpoint to change username or email yet: the page only shows them.
 * @returns {Promise<{ name: string, email: string }>}
 */
export async function getAccount() {
  const me = await apiGet('/auth/me')
  return { name: me?.username ?? '', email: me?.email ?? '' }
}

/**
 * The devices where the user is logged in.
 * ✅ CONNECTED: GET /auth/sessions
 *   → [{ sessionId, createdAt, lastUsedAt, expiresAt, ipAddress, userAgent, currentSession }]
 * @returns {Promise<{ id: string, device: string, lastUsedAt: string, current: boolean }[]>}
 */
export async function getSessions() {
  const sessions = (await apiGet('/auth/sessions')) ?? []
  return sessions
    .map((s) => ({ id: s.sessionId, device: deviceName(s.userAgent), lastUsedAt: s.lastUsedAt ?? s.createdAt, current: Boolean(s.currentSession) }))
    .sort((a, b) => Number(b.current) - Number(a.current) || String(b.lastUsedAt).localeCompare(String(a.lastUsedAt)))
}

/**
 * Logs out from ALL the devices (this one included).
 * ✅ CONNECTED: POST /auth/logout-all → the backend closes every session.
 * The token is deleted from this browser anyway.
 * @returns {Promise<void>}
 */
export async function exitEverywhere() {
  try {
    await apiPost('/auth/logout-all')
  } finally {
    clearToken()
  }
}

/**
 * A short, readable device name from the browser "user agent" (shown to the user, in Italian).
 * e.g. "Mozilla/5.0 (Windows NT 10.0; ...) Chrome/131..." → "Chrome su Windows"
 * @param {string} [userAgent='']
 * @returns {string}
 */
export function deviceName(userAgent = '') {
  const ua = userAgent ?? ''
  const browser = /Edg\//.test(ua)
    ? 'Edge'
    : /OPR\//.test(ua)
      ? 'Opera'
      : /Firefox\//.test(ua)
        ? 'Firefox'
        : /Chrome\//.test(ua)
          ? 'Chrome'
          : /Safari\//.test(ua)
            ? 'Safari'
            : null
  const system = /Android/.test(ua)
    ? 'Android'
    : /iPhone|iPad|iPod/.test(ua)
      ? 'iOS'
      : /Windows/.test(ua)
        ? 'Windows'
        : /Mac OS X|Macintosh/.test(ua)
          ? 'macOS'
          : /Linux/.test(ua)
            ? 'Linux'
            : null
  if (browser && system) return `${browser} su ${system}`
  return browser ?? system ?? 'Dispositivo sconosciuto'
}
