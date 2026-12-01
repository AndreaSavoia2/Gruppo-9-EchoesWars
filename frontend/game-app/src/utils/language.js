// 🌍 App language.
// For now there are two languages: Italian and English.
// ⚠️ The choice is saved only in the browser (localStorage): the backend has no "language" field yet.

/** The available languages: code (for the lang attribute), name in Italian and name in the language itself. */
export const LANGUAGES = [
  { code: 'it', name: 'Italiano', originalName: 'Italiano' },
  { code: 'en', name: 'Inglese', originalName: 'English' },
]

const STORAGE_KEY = 'echoeswar_language' // name of the "drawer" in localStorage

/**
 * The language of the app, chosen in this order:
 *   1. "?lang=en" in the address (the static website passes it in its "Accedi" / "Log in" links) → it is also saved
 *   2. the language saved in the browser (last choice, from the link or from Profile → Language)
 *   3. the browser language (English if the browser is in English, otherwise Italian)
 * @returns {{ code: string, name: string, originalName: string }}
 */
export function chosenLanguage() {
  const find = (code) => LANGUAGES.find((language) => language.code === code)

  const fromLink = find(new URLSearchParams(window.location.search).get('lang'))
  if (fromLink) {
    remember(fromLink.code)
    return fromLink
  }

  let saved = null
  try {
    saved = localStorage.getItem(STORAGE_KEY)
  } catch {
    // localStorage not available (e.g. private browsing)
  }
  if (find(saved)) return find(saved)

  return navigator.language?.startsWith('en') ? find('en') : LANGUAGES[0]
}

/**
 * Saves the language code in the browser.
 * @param {string} code - "it" or "en"
 * @returns {void}
 */
function remember(code) {
  try {
    localStorage.setItem(STORAGE_KEY, code)
  } catch {
    // nothing to do: the choice is valid while the page stays open
  }
}

/**
 * Saves the chosen language and applies it to the page.
 * @param {string} code - "it" or "en"
 * @returns {void}
 */
export function saveLanguage(code) {
  remember(code)
  applyLanguage()
}

/**
 * Writes the language into the lang attribute of the page (<html lang="it">).
 * Screen readers need it to read with the right pronunciation.
 * @returns {void}
 */
export function applyLanguage() {
  document.documentElement.lang = chosenLanguage().code
}
