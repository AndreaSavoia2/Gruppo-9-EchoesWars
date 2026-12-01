// 🔑 The JWT token: the "wristband" that proves who the user is.
//
// How it works:
//   1. on the Login page the user writes email and password → POST /auth/login
//   2. the backend answers with a token: we save it in the browser (localStorage)
//   3. client.js adds it to every request: "Authorization: Bearer <token>"
//   4. on "Esci" (log out) we delete it
//
// localStorage is like a small drawer of the browser: it keeps the token
// even if the page is closed and opened again.

// name of the "drawer" in localStorage
const STORAGE_KEY = 'echoeswar_token'

/**
 * Reads the saved token (null if there is none).
 * @returns {string|null}
 */
export function readToken() {
  try {
    return localStorage.getItem(STORAGE_KEY)
  } catch {
    // localStorage can be blocked (e.g. private browsing): we behave as if there is no token
    return null
  }
}

/**
 * Saves the token in localStorage.
 * @param {string} token
 * @returns {void}
 */
export function saveToken(token) {
  try {
    localStorage.setItem(STORAGE_KEY, token)
  } catch {
    // nothing to do: the token will only stay valid while the page is open
  }
}

/**
 * Deletes the token from localStorage.
 * @returns {void}
 */
export function clearToken() {
  try {
    localStorage.removeItem(STORAGE_KEY)
  } catch {
    // nothing to do
  }
}

/**
 * Goes to the Login page, reloading the app (so all the old data is forgotten).
 * The reason decides the message shown on the Login page.
 * @param {'expired'|'logout'|'password'} [reason]
 * @returns {void}
 */
export function goToLogin(reason) {
  window.location.href = reason ? `/login?reason=${reason}` : '/login'
}
