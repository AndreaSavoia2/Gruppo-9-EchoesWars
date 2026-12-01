// 🌐 Links to the static website (Alessia's pages), used by the navbar of Login and Register.
//
// VITE_SITE_URL in the .env = address of the website, e.g. http://localhost:5500/
// Without it the links point to the same address as the app ("/").
// ⚠️ TO BE CONFIRMED with Alessia: the names of the pages of the website.

const SITE_URL = import.meta.env.VITE_SITE_URL ?? '/'

/**
 * Full address of a page of the website.
 * @param {string} page - e.g. "regolamento/"
 * @returns {string}
 */
export function siteLink(page = '') {
  return SITE_URL.replace(/\/?$/, '/') + page
}

// The main links of the navbar: text key (see i18n) + page
export const SITE_PAGES = [
  { label: 'site.rules', page: 'regolamento/' },
  { label: 'site.factions', page: 'fazioni/' },
  { label: 'site.gallery', page: 'galleria/' },
  { label: 'site.glossary', page: 'glossario/' },
  { label: 'site.about', page: 'chi-siamo/' },
]

// Pages linked by the registration form
export const TERMS_PAGE = 'termini/'
export const PRIVACY_PAGE = 'privacy/'
