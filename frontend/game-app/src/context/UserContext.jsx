import { createContext, useContext, useEffect, useState } from 'react'
import { getUser } from '../api/user'
import { getRequests } from '../api/requests'
import { countIncomingTrades } from '../api/trades'
import { useAutoRefresh } from '../hooks/useAutoRefresh'

// The "context" is a shared box: the user data is downloaded ONCE
// and any component can read it with useUser(), without passing it by hand
// from component to component (like the UserContext of SkillSwap).
//
// Inside the box:
//   data, loading, error → the user (name, credits...), while it loads, and the error if any
//   reload               → downloads the data again (e.g. the credits changed after a match)
//   welcomeSeen / markWelcomeSeen → remember that the user has just finished (or skipped)
//                                   the welcome, so they do not go back to it
//   notifications        → { requests, trades }: how many are waiting (purple dot in the menu),
//                          checked again every 30 seconds
//   reloadNotifications  → checks them again now (e.g. after accepting a request)
const UserContext = createContext(null)

/**
 * Downloads the user data only once and makes it available to the whole app.
 *
 * @param {object} props - the component props
 * @param {React.ReactNode} props.children
 * @returns {JSX.Element}
 */
export function UserProvider({ children }) {
  const [data, setData] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const [welcomeSeen, setWelcomeSeen] = useState(false)
  const [notifications, setNotifications] = useState({ requests: 0, trades: 0 })

  /** Downloads the user data. It is also called by the pages when the credits change. */
  async function reload() {
    try {
      setData(await getUser())
      setError(null)
    } catch (err) {
      setError(err)
    } finally {
      setLoading(false)
    }
  }

  /** Counts the requests and the trade proposals waiting for an answer. */
  async function reloadNotifications() {
    // allSettled: if one of the two fails, the other one is still shown
    const [requests, trades] = await Promise.allSettled([getRequests(), countIncomingTrades()])
    setNotifications({
      requests: requests.status === 'fulfilled' ? requests.value.length : 0,
      trades: trades.status === 'fulfilled' ? trades.value : 0,
    })
  }

  // [] = only once, when the app opens
  useEffect(() => {
    reload()
    reloadNotifications()
  }, [])

  // Then every 30 seconds (only while the tab is visible): credits and notifications
  useAutoRefresh(() => {
    reload()
    reloadNotifications()
  }, 30)

  const value = {
    data,
    loading,
    error,
    reload,
    welcomeSeen,
    markWelcomeSeen: () => setWelcomeSeen(true),
    notifications,
    reloadNotifications,
  }
  return <UserContext.Provider value={value}>{children}</UserContext.Provider>
}

/**
 * Reads the shared user data: const { data, loading, error, reload } = useUser()
 * @returns {object}
 */
export function useUser() {
  return useContext(UserContext)
}
