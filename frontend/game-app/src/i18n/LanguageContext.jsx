import { createContext, useContext, useState } from 'react'
import { chosenLanguage, saveLanguage } from '../utils/language'
import { LOCALES, translate, translateValue } from './translate'

// Translations: one dictionary of texts per language.
// The pages do not write the texts directly: they ask for them with t('key').
//   t('menu.play')                       → "Gioca" or "Play"
//   t('register.passwordHint', { min: 12 }) → "Almeno 12 caratteri." / "At least 12 characters."
const LanguageContext = createContext(null)

/**
 * Keeps the chosen language and gives the t() function to the whole app.
 * When the language changes, every page is drawn again with the new texts.
 *
 * @param {object} props - the component props
 * @param {React.ReactNode} props.children
 * @returns {JSX.Element}
 */
export function LanguageProvider({ children }) {
  const [language, setLanguage] = useState(chosenLanguage().code)

  /**
   * Changes the language: saves it in the browser and redraws the pages.
   * @param {string} code - "it" or "en"
   * @returns {void}
   */
  function changeLanguage(code) {
    saveLanguage(code)
    setLanguage(code)
  }

  /**
   * The text of a key in the chosen language.
   * If the key is missing in that language, it uses the Italian text; if it is missing there too, the key itself.
   * @param {string} key - e.g. "menu.play"
   * @param {Object<string, string|number>} [values] - values to put in the {placeholders}
   * @returns {string}
   */
  function t(key, values = {}) {
    return translate(key, values, language)
  }

  /**
   * A value of the game in the chosen language: rarities, Echoes and schools.
   * Inside the app these values stay in Italian (they are used by filters and colours):
   * only what is shown on screen is translated.
   *   label('Rara') → "Rara" or "Rare"   ·   label('Sapienza') → "Sapienza" or "Wisdom"
   * @param {string} name - the Italian value
   * @returns {string}
   */
  function label(name) {
    return translateValue(name, language)
  }

  const value = { language, locale: LOCALES[language] ?? LOCALES.it, changeLanguage, t, label }
  return <LanguageContext.Provider value={value}>{children}</LanguageContext.Provider>
}

/**
 * Reads the language tools: const { t, label, language, locale, changeLanguage } = useLanguage()
 * @returns {{ t: Function, label: Function, language: string, locale: string, changeLanguage: Function }}
 */
export function useLanguage() {
  return useContext(LanguageContext)
}
