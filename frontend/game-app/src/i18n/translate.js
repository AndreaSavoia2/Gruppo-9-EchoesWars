import it from './it'
import en from './en'
import { chosenLanguage } from '../utils/language'

// Translations for the files that are NOT React components (api, utils...).
// The components use useLanguage().t, which does the same thing.
//   translate('menu.play')                      → "Gioca" or "Play"
//   translate('trades.paused', { hours: 48 })   → the {hours} placeholder is filled in

export const TEXTS = { it, en }

// For numbers and dates: "1.250" in Italian, "1,250" in English
export const LOCALES = { it: 'it-IT', en: 'en-GB' }

/**
 * The text of a key in the given language (default: the language chosen now).
 * If the key is missing in that language, it uses the Italian text; if it is missing there too, the key itself.
 * @param {string} key - e.g. "menu.play"
 * @param {Object<string, string|number>} [values] - values to put in the {placeholders}
 * @param {string} [language] - "it" or "en"
 * @returns {string}
 */
export function translate(key, values = {}, language = chosenLanguage().code) {
  const text = TEXTS[language]?.[key] ?? TEXTS.it[key] ?? key
  return text.replace(/\{(\w+)\}/g, (match, name) => String(values[name] ?? match))
}

/**
 * A value of the game in the given language (rarities, Echoes, schools, sort options).
 *   translateValue('Rara') → "Rara" or "Rare"
 * @param {string} name - the Italian value used inside the app
 * @param {string} [language]
 * @returns {string}
 */
export function translateValue(name, language = chosenLanguage().code) {
  return TEXTS[language]?.[`value.${name}`] ?? name
}

/**
 * Locale for numbers and dates in the chosen language: "it-IT" or "en-GB".
 * @returns {string}
 */
export function currentLocale() {
  return LOCALES[chosenLanguage().code] ?? LOCALES.it
}
