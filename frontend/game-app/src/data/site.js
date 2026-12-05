// Links to the static website, used by the navbar of Login and Register.
//
// VITE_SITE_URL in the .env = address of the website, e.g. http://localhost:5500/
// Without it the links point to the same address as the app ("/").
// Every page has an Italian and an English address (same pages as the website navbar).

const SITE_URL = import.meta.env.VITE_SITE_URL ?? '/'

/**
 * Full address of a page of the website, in the chosen language.
 *   siteLink(SITE_HOME, 'en')        → "http://localhost:5500/en/"
 *   siteLink(TERMS_PAGE, 'it')       → "http://localhost:5500/termini-condizioni/"
 * @param {{ it: string, en: string }} page - the page in the two languages
 * @param {string} [language='it'] - "it" or "en"
 * @returns {string}
 */
export function siteLink(page, language = 'it') {
  return SITE_URL.replace(/\/?$/, '/') + (page[language] ?? page.it)
}

// Home page of the website
export const SITE_HOME = { it: '', en: 'en/' }

// The main links of the navbar: text key (see i18n) + page
export const SITE_PAGES = [
  { label: 'site.rules', it: 'regolamento/', en: 'en/rules/' },
  { label: 'site.echoesAndSchools', it: 'echi-e-scuole/', en: 'en/echoes-and-schools/' },
  { label: 'site.cards', it: 'carte/', en: 'en/cards/' },
  { label: 'site.glossary', it: 'glossario/', en: 'en/glossary/' },
  { label: 'site.about', it: 'chi-siamo/', en: 'en/about-us/' },
]

// Pages linked by the registration form
export const TERMS_PAGE = { it: 'termini-condizioni/', en: 'en/terms-and-conditions/' }
export const PRIVACY_PAGE = { it: 'privacy/', en: 'en/privacy-policy/' }
