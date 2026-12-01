import { useEffect, useState } from 'react'
import { Link } from 'react-router'
import AppLayout from '../components/AppLayout'
import PageHeader from '../components/PageHeader'
import Notice from '../components/Notice'
import Button, { LinkButton } from '../components/Button'
import Modal from '../components/Modal'
import Skeleton from '../components/Skeleton'
import ErrorMessage from '../components/ErrorMessage'
import { exitEverywhere, getAccount, getSessions } from '../api/profile'
import { goToLogin } from '../api/token'
import { readableDate } from '../utils/text'
import './AccountData.scss'

/**
 * /profile/data · "Modifica dati": account data and logged-in devices.
 *   - username and email (read only: the backend cannot change them yet)
 *   - link to "Cambia password"
 *   - the devices where the account is open, with "Esci da tutti i dispositivi"
 *
 * @returns {JSX.Element}
 */
export default function AccountData() {
  const [account, setAccount] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)

  /** Downloads name and email */
  async function loadAccount() {
    try {
      setAccount(await getAccount())
      setError(null)
    } catch (err) {
      setError(err)
    } finally {
      setLoading(false)
    }
  }

  // [] = only once, when the page opens
  useEffect(() => {
    loadAccount()
  }, [])

  const [sessions, setSessions] = useState(null)
  const [sessionsLoading, setSessionsLoading] = useState(true)
  const [sessionsError, setSessionsError] = useState(null)

  /** Downloads the devices where the account is open */
  async function loadSessions() {
    try {
      setSessions(await getSessions())
      setSessionsError(null)
    } catch (err) {
      setSessionsError(err)
    } finally {
      setSessionsLoading(false)
    }
  }

  // [] = only once, when the page opens
  useEffect(() => {
    loadSessions()
  }, [])
  const [confirmOpen, setConfirmOpen] = useState(false)
  const [exiting, setExiting] = useState({ inProgress: false, error: null })
  const closeConfirm = () => setConfirmOpen(false)

  /** Logs out from every device and goes back to the login page. */
  async function exitAll() {
    setExiting({ inProgress: true, error: null })
    try {
      await exitEverywhere()
      goToLogin('logout')
    } catch {
      setExiting({ inProgress: false, error: 'Non è stato possibile uscire dai dispositivi. Riprova.' })
    }
  }

  return (
    <AppLayout mobileBackground={null}>
      <div className="account-data__column">
        <PageHeader title="Modifica dati" subtitle="I dati del tuo account e i dispositivi collegati." />
        <Link to="/profile" className="account-data__link">
          ‹ Profilo
        </Link>

        {/* Account data */}
        <section aria-labelledby="account-title" className="account-data__section">
          <h2 id="account-title" className="account-data__heading">
            Account
          </h2>
          {loading && <Skeleton className="account-data__skeleton" />}
          {error && <ErrorMessage />}
          {account && (
            <dl className="account-data__list">
              <div>
                <dt className="account-data__term">Nome utente</dt>
                <dd className="account-data__value">@{account.name}</dd>
              </div>
              <div>
                <dt className="account-data__term-2">Email</dt>
                <dd className="account-data__value-2">{account.email}</dd>
              </div>
            </dl>
          )}
          <Notice kind="info">Per ora nome utente ed email non si possono cambiare dall’app.</Notice>
          <LinkButton to="/profile/password" variant="secondary" className="account-data__button">
            Cambia password
          </LinkButton>
        </section>

        {/* Logged-in devices */}
        <section aria-labelledby="devices-title" className="account-data__section-2">
          <h2 id="devices-title" className="account-data__heading-2">
            Dispositivi collegati
          </h2>
          {sessionsLoading && <Skeleton className="account-data__skeleton-2" />}
          {sessionsError && <ErrorMessage text="Impossibile caricare i dispositivi. Riprova più tardi." />}
          {sessions && (
            <ul className="account-data__list-2">
              {sessions.map((session) => (
                <li key={session.id} className="account-data__item">
                  <span className="account-data__label">
                    {session.device}
                    {session.current && <span className="account-data__label-2">● Questo dispositivo</span>}
                  </span>
                  <span className="account-data__label-3">Ultimo uso: {readableDate(session.lastUsedAt)}</span>
                </li>
              ))}
            </ul>
          )}
          <Button
            variant="destructive"
            onClick={() => setConfirmOpen(true)}
            className="account-data__button-2"
          >
            Esci da tutti i dispositivi
          </Button>
          {exiting.error && <ErrorMessage text={exiting.error} />}
        </section>
      </div>

      {confirmOpen && (
        <Modal title="Uscire da tutti i dispositivi?" onClose={closeConfirm}>
          <p className="account-data__text">
            L’account verrà chiuso su tutti i dispositivi, anche su questo. Per giocare di nuovo dovrai accedere con email e
            password.
          </p>
          <Button variant="destructive" onClick={exitAll} disabled={exiting.inProgress}>
            {exiting.inProgress ? 'Uscita in corso…' : 'Esci ovunque'}
          </Button>
          <Button variant="secondary" onClick={closeConfirm}>
            Annulla
          </Button>
        </Modal>
      )}
    </AppLayout>
  )
}
