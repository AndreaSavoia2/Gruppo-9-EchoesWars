import TopBar from './TopBar'
import SidebarNav from './SidebarNav'
import BottomNav from './BottomNav'
import './AppLayout.scss'

/**
 * The "shell" of every page of the app:
 * background + side menu (desktop) + top bar + bottom menu (mobile).
 * Every page puts its content inside with {children}.
 * mobileBackground / desktopBackground: some pages have a different background image.
 * hideMobileMenu: on some screens (e.g. deck choice) instead of the bottom
 * menu there is a bar with the action button.
 *
 * @param {object} props - the component props
 * @param {string} props.activePage - id of the current menu entry
 * @param {boolean} [props.hideMobileMenu=false]
 * @param {boolean} [props.lockMenu=false] - menu and profile button not clickable
 *   (e.g. while searching an opponent: leaving the page would lose the match)
 * @param {string|null} [props.mobileBackground='/images/app-background.png']
 * @param {string} [props.desktopBackground='/images/desktop-background.png']
 * @param {React.ReactNode} props.children
 * @returns {JSX.Element}
 */
export default function AppLayout({
  activePage,
  hideMobileMenu = false,
  lockMenu = false,
  mobileBackground = '/images/app-background.png',
  desktopBackground = '/images/desktop-background.png',
  children,
}) {
  return (
    <div className="app-layout">
      {/* Decorative background: different image for mobile and desktop + cream veil */}
      <div aria-hidden="true" className="app-layout__box">
        <picture>
          <source media="(min-width: 1024px)" srcSet={desktopBackground} />
          {/* mobileBackground = null → no image on mobile, only the cream colour */}
          <img
            src={mobileBackground ?? desktopBackground}
            alt=""
            className={`app-layout__image ${mobileBackground ? '' : 'app-layout__image--not-mobile-background'}`}
          />
        </picture>
        <div className="app-layout__box-2" />
      </div>

      <SidebarNav activePage={activePage} locked={lockMenu} />

      <div className="app-layout__column">
        <TopBar locked={lockMenu} />
        {/* pb-28 on mobile: leaves room for the bottom menu */}
        <main className="app-layout__main">{children}</main>
      </div>

      {!hideMobileMenu && <BottomNav activePage={activePage} />}
    </div>
  )
}
