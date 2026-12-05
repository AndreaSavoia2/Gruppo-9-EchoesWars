import { Link } from 'react-router'
import { useUser } from '../context/UserContext'
import Skeleton from './Skeleton'
import { useLanguage } from '../i18n/LanguageContext'
import './TopBar.scss'


/**
 * Top bar: profile button, user name and credits.
 * Name and credits come from the backend (useUser).
 *
 * @param {object} props - the component props
 * @param {boolean} [props.locked=false] - the profile button cannot be clicked
 * @returns {JSX.Element}
 */
export default function TopBar({ locked = false }) {
  const { data: user, loading } = useUser()
  const { t, locale } = useLanguage()
  // Formats the credits in the chosen language: 1250 → "1.250" (it) or "1,250" (en)
  // (useGrouping: 'always' is needed because in Italian, by default, 1250 has no dot)
  const creditFormat = new Intl.NumberFormat(locale, { useGrouping: 'always' })

  return (
    <header className="top-bar">
      {/* Profile button: circle with the user icon */}
      {locked ? (
        <span aria-hidden="true" className="top-bar__link top-bar__link--locked">
          <img src="/icons/avatar.svg" alt="" className="top-bar__icon-2" />
        </span>
      ) : (
        <Link to="/profile" aria-label={t('topbar.profile')} className="top-bar__link">
          <img src="/icons/avatar.svg" alt="" className="top-bar__icon-2" />
        </Link>
      )}

      {/* flex-1 = "take all the free space" → pushes the credits to the right */}
      <div className="top-bar__box">
        {loading ? (
          <Skeleton className="top-bar__skeleton" />
        ) : (
          <p className="top-bar__text">{user?.name}</p>
        )}
      </div>

      {/* Credits: we only show them once they have arrived */}
      {loading ? (
        <Skeleton className="top-bar__skeleton-2" />
      ) : (
        user && (
          <div className="top-bar__row">
            <img src="/icons/credits.svg" alt="" className="top-bar__icon-3" />
            <span className="top-bar__label">
              {creditFormat.format(user.credits)}
              <span className="visually-hidden"> {t('topbar.credits')}</span>
            </span>
          </div>
        )
      )}
    </header>
  )
}
