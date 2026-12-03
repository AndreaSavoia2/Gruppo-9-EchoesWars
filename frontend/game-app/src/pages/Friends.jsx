import { useEffect, useState } from 'react'
import AppLayout from '../components/AppLayout'
import PageHeader from '../components/PageHeader'
import Tabs from '../components/Tabs'
import Notice from '../components/Notice'
import Modal from '../components/Modal'
import Button from '../components/Button'
import Skeleton from '../components/Skeleton'
import ErrorMessage from '../components/ErrorMessage'
import InitialsAvatar from '../components/friends/InitialsAvatar'
import RequestCard from '../components/friends/RequestCard'
import { useRequestAction } from '../hooks/useRequestAction'
import { addFriend, removeFriend, getFriendList } from '../api/friends'
import { getRequests } from '../api/requests'
import { useLanguage } from '../i18n/LanguageContext'
import { useAutoRefresh } from '../hooks/useAutoRefresh'
import './Friends.scss'

/**
 * /friends
 *
 * @returns {JSX.Element}
 */
export default function Friends() {
  const { t } = useLanguage()
  const [friends, setFriends] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)

  /** Downloads the list of friends */
  async function loadFriends() {
    try {
      setFriends(await getFriendList())
      setError(null)
    } catch (err) {
      setError(err)
    } finally {
      setLoading(false)
    }
  }

  // [] = only once, when the page opens
  useEffect(() => {
    loadFriends()
  }, [])

  const [requests, setRequests] = useState(null)

  /** Downloads the received requests */
  async function loadRequests() {
    try {
      setRequests(await getRequests())
    } catch (err) {
      console.error(err)
    }
  }

  // [] = only once, when the page opens
  useEffect(() => {
    loadRequests()
  }, [])

  // Then again every 20 seconds while the page is open (new friend requests)
  useAutoRefresh(loadRequests, 20)
  const friendRequests = requests?.filter((r) => r.kind === 'friendship') ?? []

  /** When you accept a friendship both the friends and the requests change: reload both. */
  function reloadAll() {
    loadFriends()
    loadRequests()
  }
  const actions = useRequestAction(reloadAll)

  const [name, setName] = useState('')
  const [addOutcome, setAddOutcome] = useState(null)
  const [toDelete, setToDelete] = useState(null)
  const [removing, setRemoving] = useState(false)
  const [removeError, setRemoveError] = useState(null)

  /** Opens the confirmation window for a friend. */
  function askDelete(friend) {
    setRemoveError(null)
    setToDelete(friend)
  }
  const closeDelete = () => setToDelete(null)

  /** Sends a friend request to the typed name. */
  async function add(event) {
    event.preventDefault() // the form must not reload the page
    const cleaned = name.trim()
    if (!cleaned) return
    const withAt = cleaned.startsWith('@') ? cleaned : `@${cleaned}`
    try {
      await addFriend(withAt)
      setAddOutcome({ kind: 'success', text: t('friends.requestSent', { name: withAt }) })
      setName('')
    } catch {
      setAddOutcome({ kind: 'error', text: t('friends.notFound', { name: withAt }) })
    }
  }

  /** Removes the friend chosen in the confirmation window. */
  async function remove() {
    setRemoving(true)
    setRemoveError(null)
    try {
      // Until the friend list gives the friendshipId, the user id is sent:
      // if the backend refuses it, the error below shows its answer
      await removeFriend(toDelete.friendshipId ?? toDelete.id)
      setToDelete(null)
      loadFriends()
    } catch (err) {
      // 409: there is an open trade proposal between the two players
      if (err.status === 409) setRemoveError(t('friends.removeBlocked'))
      else setRemoveError(t('friends.removeFailed', { detail: err.status ? `${err.status} ${err.message ?? ''}`.trim() : err.kind }))
    } finally {
      setRemoving(false)
    }
  }

  const friendCount = friends?.length ?? 0
  const subtitle = friends && requests ? t('friends.subtitle', { friends: friendCount, requests: friendRequests.length }) : ' '

  const addForm = (
    <form onSubmit={add} className="friends">
      <label className="visually-hidden" htmlFor="cerca-amico">{t('friends.usernameToAdd')}</label>
      <input
        id="cerca-amico"
        type="text"
        value={name}
        onChange={(event) => setName(event.target.value)}
        placeholder={t('friends.searchByUsername')}
        className="friends__input"
      />
      <Button type="submit" className="friends__button">{t('friends.add')}</Button>
    </form>
  )

  return (
    <AppLayout activePage="friends">
      <div className="friends__column">
        <PageHeader title={t('friends.friends')} subtitle={subtitle} />

        <div className="friends__column-2">
          <section className="friends__section">
            <h2 className="friends__heading">{t('friends.yourFriends', { friendCount })}</h2>
            {addForm}
            {addOutcome && <Notice kind={addOutcome.kind}>{addOutcome.text}</Notice>}

            {/* Mobile: Friends / Requests tabs */}
            <div className="friends__box">
              <Tabs
                tabs={[
                  { id: 'friends', label: t('friends.friends2', { friendCount }), path: '/friends' },
                  { id: 'richieste', label: t('friends.requests', { count: friendRequests.length }), path: '/requests?tab=friendship' },
                ]}
                active="friends"
                label={t('friends.friendsAndRequests')}
              />
            </div>

            {loading && <Skeleton className="friends__skeleton" />}
            {error && <ErrorMessage />}

            {friends?.length === 0 && (
              <div className="friends__column-3">
                <span aria-hidden="true" className="friends__label-2">
                  👥
                </span>
                <h3 className="friends__subheading">{t('friends.youHaveNoFriends')}</h3>
                <p>{t('friends.writeAPlayerS')}</p>
              </div>
            )}

            {friends?.length > 0 && (
              <ul className="friends__list">
                {friends.map((friend) => (
                  <li key={friend.id} className="friends__item">
                    <InitialsAvatar name={friend.name} />
                    <span className="friends__label-3">{friend.name}</span>
                    <button
                      type="button"
                      onClick={() => askDelete(friend)}
                      aria-label={t('friends.removeFromYourFriends', { name: friend.name })}
                      className="friends__button-2"
                    >
                      <img src="/icons/trash.svg" alt="" className="friends__icon" />
                    </button>
                  </li>
                ))}
              </ul>
            )}
          </section>

          {/* Desktop: friend requests on the right */}
          <aside className="friends__aside">
            <h2 className="friends__heading-2">{t('friends.requests', { count: friendRequests.length })}</h2>
            {actions.message && <Notice kind={actions.message.kind}>{actions.message.text}</Notice>}
            {friendRequests.length === 0 && <p>{t('friends.noFriendRequests')}</p>}
            {friendRequests.map((request) => (
              <RequestCard
                key={request.id}
                request={request}
                compact
                onAccept={() => actions.accept(request)}
                onDecline={() => actions.decline(request)}
              />
            ))}
          </aside>
        </div>
      </div>

      {/* Remove friend */}
      {toDelete && (
        <Modal title={t('friends.removeFromYourFriends2', { name: toDelete.name })} onClose={closeDelete}>
          <p className="friends__text-2">{t('friends.youWillNoLonger')}</p>
          {removeError && <Notice kind="error">{removeError}</Notice>}
          <Button variant="destructive" onClick={remove} disabled={removing}>
            {removing ? t('friends.removing') : t('friends.removeFriend')}
          </Button>
          <Button variant="secondary" onClick={closeDelete}>{t('friends.cancel')}</Button>
        </Modal>
      )}
    </AppLayout>
  )
}
