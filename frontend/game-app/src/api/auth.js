import { apiPost } from './client'
import { saveToken } from './token'

/**
 * Logs in with email and password and saves the token.
 * ✅ CONNECTED: POST /auth/login { email, password } → { accessToken, tokenType, expiresAt }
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
 * Creates a new account and logs in straight away.
 * ✅ CONNECTED: POST /auth/register { username, email, password } → 201
 * Errors: 409 = username or email already used · 400 = data not valid
 * (username up to 20 characters, password from 12 to 72 characters).
 * @param {string} username
 * @param {string} email
 * @param {string} password
 * @returns {Promise<void>}
 */
export async function register(username, email, password) {
  await apiPost('/auth/register', { username, email, password })
  await login(email, password)
}
