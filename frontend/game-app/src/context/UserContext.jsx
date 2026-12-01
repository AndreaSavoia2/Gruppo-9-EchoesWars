import { createContext, useContext, useEffect, useState } from 'react'
import { getUser } from '../api/user'

// The "context" is a shared box: the user data is downloaded ONCE
// and any component can read it with useUser(), without passing it by hand
// from component to component (like the UserContext of SkillSwap).
//
// Inside the box:
//   data, loading, error → the user (name, credits...), while it loads, and the error if any
//   reload               → downloads the data again (e.g. the credits changed after a match)
//   welcomeSeen / markWelcomeSeen → remember that the user has just finished (or skipped)
//                                   the welcome, so they do not go back to it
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

  // [] = only once, when the app opens
  useEffect(() => {
    reload()
  }, [])

  const value = { data, loading, error, reload, welcomeSeen, markWelcomeSeen: () => setWelcomeSeen(true) }
  return <UserContext.Provider value={value}>{children}</UserContext.Provider>
}

/**
 * Reads the shared user data: const { data, loading, error, reload } = useUser()
 * @returns {object}
 */
export function useUser() {
  return useContext(UserContext)
}
