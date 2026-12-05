import { useState } from 'react'
import { useNavigate } from 'react-router'
import { acceptFriendRequest, declineFriendRequest } from '../api/requests'
import { rejectChallenge } from '../api/challenges'
import { useUser } from '../context/UserContext'
import { translate } from '../i18n/translate'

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
      setMessage({ kind: 'success', text: translate('api.friendAdded', { name: request.from.name }) })
      reload()
      reloadNotifications() // the purple dot in the menu updates straight away
    } catch {
      setMessage({ kind: 'error', text: translate('api.actionFailed') })
    }
  }

  /** Declines a request and shows a message. */
  async function decline(request) {
    try {
      // Friend requests and challenges use different endpoints
      if (request.kind === 'friendship') await declineFriendRequest(request.id)
      else await rejectChallenge(request.id)
      setMessage({ kind: 'info', text: translate('api.requestDeclined', { name: request.from.name }) })
      reload()
      reloadNotifications() // the purple dot in the menu updates straight away
    } catch {
      setMessage({ kind: 'error', text: translate('api.actionFailed') })
    }
  }

  return { message, accept, decline }
}
