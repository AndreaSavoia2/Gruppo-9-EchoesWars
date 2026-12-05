import './AuthLayout.scss'

/**
 * Layout of the Login and Register pages.
 *   Mobile:  only the form, on the cream background.
 *   Desktop: background image + the form in a card in the middle.
 *   No navbar: on these pages the user has only to log in or sign up.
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

