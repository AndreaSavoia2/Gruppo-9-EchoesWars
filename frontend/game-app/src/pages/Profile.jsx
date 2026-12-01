import { useEffect, useState } from 'react'
import AppLayout from '../components/AppLayout'
import PageHeader from '../components/PageHeader'
import Button, { LinkButton } from '../components/Button'
import Modal from '../components/Modal'
import LinkRow from '../components/LinkRow'
import Skeleton from '../components/Skeleton'
import ErrorMessage from '../components/ErrorMessage'
import { exit, getProfile } from '../api/profile'
import { goToLogin } from '../api/token'
import './Profile.scss'

/**
 * 11 / D11 · /profile
 *
 * @returns {JSX.Element}
 */
export default function Profile() {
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

  const logins = profile?.logins
  // Every entry: on which screens it appears (from the Figma, mobile and desktop have slightly different entries)
  const entries = profile
    ? [
        { title: 'Modifica avatar', detail: 'L’immagine accanto al tuo nome', icon: '/icons/pencil.svg', path: '/profile/avatar' },
        { title: 'Modifica dati', detail: 'Nome utente, email e password', icon: '/icons/pencil.svg', path: '/profile/data' },
        { title: 'Cronologia partite', detail: `${profile.matches} partite giocate`, icon: '/icons/clock.svg', path: '/history', only: 'desktop' },
        { title: 'Lingua', detail: profile.language, icon: '/icons/globe.svg', path: '/profile/language' },
        {
          title: 'Accessi consecutivi',
          // ⚠️ Consecutive logins are not in the backend yet (logins = null)
          detail: logins
            ? `Giorno ${logins.day} di ${logins.total} · prossima ricompensa al ${logins.nextReward.day}`
            : 'Presto disponibile',
          icon: '/icons/clock.svg',
          path: '/logins',
          only: 'mobile',
        },
        { title: 'Cambia password', detail: 'Serve la password attuale', icon: '/icons/pencil.svg', path: '/profile/password', only: 'desktop' },
      ]
    : []
  const visibility = { mobile: 'profile__only-mobile', desktop: 'profile__only-desktop' }

  return (
    <AppLayout mobileBackground={null}>
      <div className="profile__column">
        <PageHeader title="Profilo" subtitle={profile ? `${profile.name} · ${profile.email}` : ' '} />

        {loading && <Skeleton className="profile__skeleton" />}
        {error && <ErrorMessage />}

        {profile && (
          <div className="profile__column-2">
            <div className="profile__column-3">
              <dl className="profile__list">
                {[
                  ['Partite', profile.matches],
                  ['Vittorie', profile.wins],
                  ['Carte', profile.cardCount],
                ].map(([name, value]) => (
                  <div key={name} className="profile__row">
                    <dt className="profile__term">{name}</dt>
                    <dd className="profile__value">{value}</dd>
                  </div>
                ))}
              </dl>

              {/* 💻 Desktop: Consecutive logins box */}
              <section className="profile__section">
                <h2 className="profile__heading">Accessi consecutivi</h2>
                {logins ? (
                  <p>
                    Sei al giorno {logins.day} di {logins.total}. Prossima ricompensa al giorno{' '}
                    {logins.nextReward.day}: {logins.nextReward.name}.
                  </p>
                ) : (
                  <p>Presto disponibile.</p>
                )}
                <LinkButton to="/logins" variant="secondary" className="profile__button">
                  Vedi le ricompense
                </LinkButton>
              </section>
            </div>

            <section className="profile__section-2">
              <h2 className="profile__heading-2">Impostazioni</h2>
              <ul className="profile__list-2">
                {entries.map((entry) => (
                  <li key={entry.title} className={visibility[entry.only] ?? ''}>
                    <LinkRow {...entry} />
                  </li>
                ))}
              </ul>
              <Button variant="destructive" onClick={() => setConfirmExit(true)} className="profile__button-2">
                Esci dall’account
              </Button>
            </section>
          </div>
        )}
      </div>

      {confirmExit && (
        <Modal title="Uscire dall’account?" onClose={close}>
          <p className="profile__text">Per giocare di nuovo dovrai accedere con email e password.</p>
          <Button variant="destructive" onClick={logOut}>
            Esci
          </Button>
          <Button variant="secondary" onClick={close}>
            Annulla
          </Button>
        </Modal>
      )}
    </AppLayout>
  )
}
