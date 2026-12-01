import { Link } from 'react-router'
import { useLanguage } from '../i18n/LanguageContext'
import { SITE_PAGES, siteLink } from '../data/site'
import './AuthLayout.scss'

/**
 * Layout of the Login and Register pages (from the Figma "Accesso" and "Registrazione").
 *   Mobile:  only the form, on the cream background.
 *   Desktop: navbar of the website + background image + the form in a card in the middle.
 *
 * @param {object} props - the component props
 * @param {'login'|'register'} props.variant - the two pages have different titles and card colours
 * @param {string} props.icon - icon in the gold square next to the title
 * @param {string} props.kicker - small text above the title
 * @param {string} props.title - title of the page
 * @param {string} props.subtitle - text under the title
 * @param {React.ReactNode} props.children - the form
 * @returns {JSX.Element}
 */
export default function AuthLayout({ variant, icon, kicker, title, subtitle, children }) {
  return (
    <div className="auth-layout">
      <SiteNavbar />
      <main className="auth-layout__stage">
        <div className={`auth-layout__card auth-layout__card--${variant}`}>
          <header className={`auth-layout__header auth-layout__header--${variant}`}>
            <div className="auth-layout__heading">
              <span className="auth-layout__symbol" aria-hidden="true">
                <img src={icon} alt="" width="21" height="21" />
              </span>
              <div className="auth-layout__titles">
                <p className="auth-layout__kicker">{kicker}</p>
                <h1 className="auth-layout__title">{title}</h1>
              </div>
            </div>
            <p className="auth-layout__subtitle">{subtitle}</p>
          </header>
          {children}
        </div>
      </main>
    </div>
  )
}

/**
 * Navbar of the website (desktop only): logo, main links, avatar that leads to Login.
 *
 * @returns {JSX.Element}
 */
function SiteNavbar() {
  const { t } = useLanguage()
  return (
    <nav className="site-navbar" aria-label={t('site.label')}>
      <a href={siteLink()} className="site-navbar__logo">
        <img src="/images/emblem.png" alt="" width="36" height="47" className="site-navbar__emblem" />
        Echoes&apos; War
      </a>
      <ul className="site-navbar__links">
        {SITE_PAGES.map((item) => (
          <li key={item.page}>
            <a href={siteLink(item.page)}>{t(item.label)}</a>
          </li>
        ))}
      </ul>
      <Link to="/login" aria-label={t('site.login')} className="site-navbar__avatar">
        <span className="site-navbar__circle">
          <img src="/icons/auth/user.svg" alt="" width="22" height="22" />
        </span>
      </Link>
    </nav>
  )
}
