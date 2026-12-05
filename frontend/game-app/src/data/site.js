// Links to the static website, used by the registration form (terms and privacy).
//
// VITE_SITE_URL in the .env = address of the website, e.g. http://localhost:5500/
// Without it the links point to the same address as the app ("/").
// Every page has an Italian and an English address.

const SITE_URL = import.meta.env.VITE_SITE_URL ?? '/'

/**
 * Full address of a page of the website, in the chosen language.
 *   siteLink(TERMS_PAGE, 'it')       → "http://localhost:5500/termini-condizioni/"
 * @param {{ it: string, en: string }} page - the page in the two languages
 * @param {string} [language='it'] - "it" or "en"
 * @returns {string}
 */
export function siteLink(page, language = 'it') {
  return SITE_URL.replace(/\/?$/, '/') + (page[language] ?? page.it)
}

// Pages linked by the registration form
export const TERMS_PAGE = { it: 'termini-condizioni/', en: 'en/terms-and-conditions/' }
export const PRIVACY_PAGE = { it: 'privacy/', en: 'en/privacy-policy/' }
