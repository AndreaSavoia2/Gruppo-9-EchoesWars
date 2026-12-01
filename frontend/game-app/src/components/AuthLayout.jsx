import './AuthLayout.scss'

/**
 * Layout of the Login and Register pages (outside the app: no menu, no top bar).
 * Mobile: image on top + form below. Desktop: image on the left + form on the right.
 *
 * @param {object} props - the component props
 * @param {string} props.title - title of the page
 * @param {string} [props.subtitle] - text under the title
 * @param {React.ReactNode} props.children - the form
 * @returns {JSX.Element}
 */
export default function AuthLayout({ title, subtitle, children }) {
  return (
    <main className="auth-layout">
      <div className="auth-layout__box">
        <img src="/images/desktop-background.png" alt="" className="auth-layout__image" />
      </div>
      <div className="auth-layout__column">
        <p className="auth-layout__title">Echoes&apos; War</p>
        <div className="auth-layout__column-2">
          <h1 className="auth-layout__title-2">{title}</h1>
          {subtitle && <p className="auth-layout__text">{subtitle}</p>}
        </div>
        {children}
      </div>
    </main>
  )
}
