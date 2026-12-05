import { useEffect, useRef, useState } from 'react'
import { Navigate, useLocation } from 'react-router'
import { useUser } from '../context/UserContext'
import { useOnline } from '../hooks/useOnline'
import ErrorScreen from './ErrorScreen'
import { useLanguage } from '../i18n/LanguageContext'
import Button, { LinkButton } from './Button'
import './AppGuard.scss'

/**
 * Checks that apply to ALL the pages, before showing them:
 *   1. no internet               → "Sei offline" screen
 *   2. the server does not answer → "Qualcosa non ha funzionato" screen
 *      (we find out from the user request, which starts on every page)
 *   3. user's first login        → goes to the welcome screens (/welcome)
 * If everything is fine it simply shows the page (children).
 *
 * @param {object} props - the component props
 * @param {React.ReactNode} props.children
 * @returns {JSX.Element}
 */
export default function AppGuard({ children }) {
  const { t } = useLanguage()
  const { online, recheck } = useOnline()
  const { data: user, error, reload, welcomeSeen } = useUser()
  const { pathname } = useLocation()
  // true after a "Riprova" (retry) that failed: we show one more message
  const [stillOffline, setStillOffline] = useState(false)

  // When the network comes back, download the user data again (it failed while offline)
  const wasOffline = useRef(false)
  useEffect(() => {
    if (online && wasOffline.current) {
      reload()
      setStillOffline(false)
    }
    wasOffline.current = !online
  }, [online, reload])

  if (!online) {
    const retry = () => {
      recheck()
      if (navigator.onLine) reload()
      else setStillOffline(true)
    }
    return (
      <ErrorScreen
        title={t('appGuard.youAreOffline')}
        text={t('appGuard.checkYourInternetConnection')}
        icon="📶"
        color="info"
      >
        {stillOffline && <p className="app-guard__caption">{t('appGuard.stillNoConnection')}</p>}
        <Button onClick={retry}>{t('appGuard.tryAgain')}</Button>
      </ErrorScreen>
    )
  }

  // error.kind comes from api/client.js: 'network' = server off, 'server' = error 500...
  if (error?.kind === 'network' || error?.kind === 'server') {
    return (
      <ErrorScreen
        title={t('appGuard.somethingWentWrong')}
        text={t('appGuard.weCannotReachThe')}
        icon="⚠️"
        color="error"
      >
        <Button onClick={reload}>{t('appGuard.tryAgain')}</Button>
        <LinkButton to="/" variant="secondary" onClick={reload}>{t('appGuard.backToHome')}</LinkButton>
      </ErrorScreen>
    )
  }

  // First login: every page leads to the welcome until it is completed
  if (user?.firstLogin && !welcomeSeen && pathname !== '/welcome') {
    return <Navigate to="/welcome" replace />
  }

  return children
}
