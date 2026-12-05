// Rules of a new password (registration, reset, change).
// Same rules as the backend (PasswordPolicy): checked here too, so the user sees
// them while typing and the form is not sent with a password the server would refuse.

export const MIN_PASSWORD = 12 // characters
export const MAX_PASSWORD_BYTES = 72 // bcrypt limit used by the backend (UTF-8 bytes: "è" counts 2)

/**
 * Number of characters, counting an emoji or a rare letter as ONE (like the backend).
 *   characters('ciao') → 4   
 * @param {string} password
 * @returns {number}
 */
const characters = (password) => [...password].length

/**
 * Size of the password in UTF-8 bytes, the unit of the bcrypt limit.
 * @param {string} password
 * @returns {number}
 */
const bytes = (password) => new TextEncoder().encode(password).length

/**
 * The rules, in the order they are shown to the user.
 * key: text key in i18n ("password.rule.<key>") · test: true when the rule is met
 *   \p{Lu} = any upper case letter (also À, É…) · \p{Ll} = any lower case letter
 *   \p{Nd} = a digit 0-9 · \p{P} \p{S} = punctuation and symbols (e.g. ! ? @ # . - € +)
 *   noSpaces: the backend refuses spaces (it is already ticked while the field is empty)
 */
export const PASSWORD_RULES = [
  { key: 'length', test: (password) => characters(password) >= MIN_PASSWORD && bytes(password) <= MAX_PASSWORD_BYTES },
  { key: 'upper', test: (password) => /\p{Lu}/u.test(password) },
  { key: 'lower', test: (password) => /\p{Ll}/u.test(password) },
  { key: 'number', test: (password) => /\p{Nd}/u.test(password) },
  { key: 'special', test: (password) => /[\p{P}\p{S}]/u.test(password) },
  { key: 'noSpaces', test: (password) => !/\s/u.test(password) },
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
