import { useEffect, useState } from 'react'
import AppLayout from '../components/AppLayout'
import PageHeader from '../components/PageHeader'
import Button from '../components/Button'
import Modal from '../components/Modal'
import LinkRow from '../components/LinkRow'
import Skeleton from '../components/Skeleton'
import ErrorMessage from '../components/ErrorMessage'
import { exit, getProfile } from '../api/profile'
import { useLanguage } from '../i18n/LanguageContext'
import { goToLogin } from '../api/token'
import './Profile.scss'

/**
 * /profile
 *
 * @returns {JSX.Element}
 */
export default function Profile() {
  const { t } = useLanguage()
  const [profile, setProfile] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)

  /** Downloads the profile data */
  async function load() {
    try {
      setProfile(await getProfile())
      setError(null)
    } catch (err) {
      setError(err)
    } finally {
      setLoading(false)
    }
  }

  // [] = only once, when the page opens
  useEffect(() => {
    load()
  }, [])
  const [confirmExit, setConfirmExit] = useState(false)
  const close = () => setConfirmExit(false)

  /** Logs out and goes back to the login page. */
  async function logOut() {
    await exit() // tells the backend and deletes the token
    // Back to the Login page
    goToLogin('logout')
  }

  // Every entry: on which screens it appears (mobile and desktop have slightly different entries)
  const entries = profile
    ? [
        { title: t('accountData.editDetails'), detail: t('profile.editDetailsHint'), icon: '/icons/pencil.svg', path: '/profile/data' },
        { title: t('matchHistory.matchHistory'), detail: t('profile.matchesPlayed', { count: profile.matches }), icon: '/icons/clock.svg', path: '/history', only: 'desktop' },
        { title: t('language.title'), detail: profile.language, icon: '/icons/globe.svg', path: '/profile/language' },
        { title: t('changePassword.changePassword'), detail: t('changePassword.youNeedTheCurrent'), icon: '/icons/pencil.svg', path: '/profile/password', only: 'desktop' },
      ]
    : []
  const visibility = { mobile: 'profile__only-mobile', desktop: 'profile__only-desktop' }

  return (
    <AppLayout mobileBackground={null}>
      <div className="profile__column">
        <PageHeader title={t('profile.profile')} subtitle={profile ? `${profile.name} · ${profile.email}` : ' '} />

        {loading && <Skeleton className="profile__skeleton" />}
        {error && <ErrorMessage />}

        {profile && (
          <div className="profile__column-2">
            <div className="profile__column-3">
              <dl className="profile__list">
                {[
                  [t('profile.matches'), profile.matches],
                  [t('profile.wins'), profile.wins],
                  [t('profile.cards'), profile.cardCount],
                ].map(([name, value]) => (
                  <div key={name} className="profile__row">
                    <dt className="profile__term">{name}</dt>
                    <dd className="profile__value">{value}</dd>
                  </div>
                ))}
              </dl>
            </div>

            <section className="profile__section-2">
              <h2 className="profile__heading-2">{t('profile.settings')}</h2>
              <ul className="profile__list-2">
                {entries.map((entry) => (
                  <li key={entry.title} className={visibility[entry.only] ?? ''}>
                    <LinkRow {...entry} />
                  </li>
                ))}
              </ul>
              <Button variant="destructive" onClick={() => setConfirmExit(true)} className="profile__button-2">{t('profile.logOut')}</Button>
            </section>
          </div>
        )}
      </div>

      {confirmExit && (
        <Modal title={t('profile.logOutOfThe')} onClose={close}>
          <p className="profile__text">{t('profile.toPlayAgainYou')}</p>
          <Button variant="destructive" onClick={logOut}>{t('profile.logOut2')}</Button>
          <Button variant="secondary" onClick={close}>{t('profile.cancel')}</Button>
        </Modal>
      )}
    </AppLayout>
  )
}
