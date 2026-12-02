import { useState } from 'react'
import { useNavigate } from 'react-router'
import { acceptFriendRequest, declineFriendRequest } from '../api/requests'
import { rejectChallenge } from '../api/challenges'
import { useUser } from '../context/UserContext'

/**
 * Logic shared by Requests and Friends: accept / decline and show a message.
 * For CHALLENGES "Accetta" (accept) leads to the deck choice.
 *
 * @param {Function} reload - reloads the list after an answer
 * @returns {object}
 */
export function useRequestAction(reload) {
  const navigate = useNavigate()
  const { reloadNotifications } = useUser()
  const [message, setMessage] = useState(null) // { kind: 'success' | 'info' | 'error', text }

  /** Accepts a request (a challenge goes to the deck choice first). */
  async function accept(request) {
    if (request.kind === 'challenge') {
      navigate(`/requests/${request.id}/deck?from=${encodeURIComponent(request.from.name)}`)
      return
    }
    try {
      await acceptFriendRequest(request.id)
      setMessage({ kind: 'success', text: `${request.from.name} è ora tuo amico. Lo trovi in Amici.` })
      reload()
      reloadNotifications() // the purple dot in the menu updates straight away
    } catch {
      setMessage({ kind: 'error', text: 'Operazione non riuscita. Riprova.' })
    }
  }

  /** Declines a request and shows a message. */
  async function decline(request) {
    try {
      // Friend requests and challenges use different endpoints
      if (request.kind === 'friendship') await declineFriendRequest(request.id)
      else await rejectChallenge(request.id)
      setMessage({ kind: 'info', text: `Hai rifiutato la richiesta di ${request.from.name}. Non riceverà nessuna notifica.` })
      reload()
      reloadNotifications() // the purple dot in the menu updates straight away
    } catch {
      setMessage({ kind: 'error', text: 'Operazione non riuscita. Riprova.' })
    }
  }

  return { message, accept, decline }
}
