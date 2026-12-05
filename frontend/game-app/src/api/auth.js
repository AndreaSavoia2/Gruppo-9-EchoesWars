import { apiGet, apiPost } from './client'
import { saveToken } from './token'

/**
 * Logs in with email and password and saves the token.
 * CONNECTED: POST /auth/login { email, password } → { accessToken, tokenType, expiresAt }
 * The backend also saves a "refresh" cookie (7 days): client.js uses it to get a new token
 * when the old one expires (it lasts 15 minutes).
 * Errors: 401 = wrong email or password.
 * @param {string} email
 * @param {string} password
 * @param {boolean} [remember=true] - "Ricordami": keep the login also after closing the browser
 * @returns {Promise<void>}
 */
export async function login(email, password, remember = true) {
  const data = await apiPost('/auth/login', { email, password })
  saveToken(data.accessToken, remember)
}

/**
 * Creates a new account. The account is NOT active yet: the backend sends an email
 * with a link, and the login works only after opening it (see verifyEmail).
 * CONNECTED: POST /auth/register { username, email, password } → 201
 * Errors: 409 = username or email already used · 400 = data not valid
 * (username up to 20 characters, password from 12 to 72 characters).
 * @param {string} username
 * @param {string} email
 * @param {string} password
 * @returns {Promise<object>}
 */
export function register(username, email, password) {
  return apiPost('/auth/register', { username, email, password })
}

// Email check after the registration (2 steps):
//   1. the backend sends an email with a link: <address of the app>/verify-email?token=...
//   2. the page /verify-email sends the token to the backend → the account becomes active

/**
 * Activates the account with the token received by email.
 * CONNECTED: GET /auth/verify-email?token=... → 200
 * Errors: 400 = token not valid, expired or already used.
 * @param {string} token - from the link in the email
 * @returns {Promise<null>}
 */
export function verifyEmail(token) {
  return apiGet('/auth/verify-email?token=' + encodeURIComponent(token))
}

/**
 * Asks the backend to send the email with the activation link again.
 * CONNECTED: POST /auth/resend-verification { email } → 200
 * The backend answers 200 also when the email does not exist or is already active
 * (so nobody can find out which emails are registered).
 * @param {string} email
 * @returns {Promise<null>}
 */
export function resendVerification(email) {
  return apiPost('/auth/resend-verification', { email })
}

// Forgot password (2 steps):
//   1. /forgot-password: the user writes the email → the backend sends an email with a link
//   2. the link opens /reset-password?token=... → the user writes the new password

/**
 * Asks the backend to send the email with the link to set a new password.
 * CONNECTED: POST /auth/password-reset/request { email } → 200
 * The backend answers 200 also when the email does not exist.
 * @param {string} email
 * @returns {Promise<null>}
 */
export function requestPasswordReset(email) {
  return apiPost('/auth/password-reset/request', { email })
}

/**
 * Sets the new password with the token received by email.
 * CONNECTED: POST /auth/password-reset/confirm { token, newPassword } → 200
 * The backend also closes all the open sessions.
 * Errors: 400 = token not valid or expired (or password not valid).
 * @param {string} token - from the link in the email
 * @param {string} newPassword - from 12 to 72 characters, as in the registration
 * @returns {Promise<null>}
 */
export function resetPassword(token, newPassword) {
  return apiPost('/auth/password-reset/confirm', { token, newPassword })
}

/**
 * Text key (see i18n) that explains why login or registration failed,
 * when it is not a "wrong data" error (those are handled by the page).
 * The full error is also written in the browser console, to help whoever is developing.
 *   'network' error  → the backend does not answer (off, wrong address, CORS)
 *   'server' error   → the backend answered with 500 or more
 *   no VITE_API_URL  → the .env file is missing
 * @param {Error & { kind?: string, status?: number }} err
 * @param {string} fallback - key used for any other error
 * @returns {{ key: string, values?: object }}
 */
export function authErrorText(err, fallback) {
  console.error('[auth]', err)
  if (err.kind === 'network') return { key: 'auth.offline' }
  if (err.kind === 'server') return { key: 'auth.server', values: { status: err.status } }
  if (!err.kind && /VITE_API_URL/.test(err.message)) return { key: 'auth.config' }
  return { key: fallback }
}
