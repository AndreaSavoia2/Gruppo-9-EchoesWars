// Rules of a new password (registration, reset, change).
// The backend only checks the length: the other rules are checked here, before sending.

export const MIN_PASSWORD = 12
export const MAX_PASSWORD = 72 // bcrypt limit used by the backend

/**
 * The rules, in the order they are shown to the user.
 * key: text key in i18n ("password.rule.<key>") · test: true when the rule is met
 *   \p{Lu} = any upper case letter (also À, É…) · \p{Ll} = any lower case letter
 *   special = anything that is not a letter, a digit or a space (e.g. ! ? @ # . -)
 */
export const PASSWORD_RULES = [
  { key: 'length', test: (password) => password.length >= MIN_PASSWORD && password.length <= MAX_PASSWORD },
  { key: 'upper', test: (password) => /\p{Lu}/u.test(password) },
  { key: 'lower', test: (password) => /\p{Ll}/u.test(password) },
  { key: 'number', test: (password) => /\p{N}/u.test(password) },
  { key: 'special', test: (password) => /[^\p{L}\p{N}\s]/u.test(password) },
]

/**
 * True when the password meets ALL the rules.
 *   isPasswordValid('ciao')               → false
 *   isPasswordValid('Echoes-War-2026')    → true
 * @param {string} password
 * @returns {boolean}
 */
export function isPasswordValid(password) {
  return PASSWORD_RULES.every((rule) => rule.test(password))
}
