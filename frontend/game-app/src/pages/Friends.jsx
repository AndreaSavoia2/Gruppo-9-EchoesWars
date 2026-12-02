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
import { useAutoRefresh } from '../hooks/useAutoRefresh'
import './Friends.scss'

/**
 * 9 · 9b · 9c / D8 · /friends
 *
 * @returns {JSX.Element}
 */
export default function Friends() {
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
  const closeDelete = () => setToDelete(null)

  /** Sends a friend request to the typed name. */
  async function add(event) {
    event.preventDefault() // the form must not reload the page
    const cleaned = name.trim()
    if (!cleaned) return
    const withAt = cleaned.startsWith('@') ? cleaned : `@${cleaned}`
    try {
      await addFriend(withAt)
      setAddOutcome({ kind: 'success', text: `Richiesta di amicizia inviata a ${withAt}.` })
      setName('')
    } catch {
      setAddOutcome({ kind: 'error', text: `Non abbiamo trovato ${withAt}. Controlla il nome utente.` })
    }
  }

  /** Removes the friend chosen in the confirmation window. */
  async function remove() {
    await removeFriend(toDelete.id)
    setToDelete(null)
    loadFriends()
  }

  const friendCount = friends?.length ?? 0
  const subtitle = friends && requests ? `${friendCount} amici · ${friendRequests.length} richieste` : ' '

  const addForm = (
    <form onSubmit={add} className="friends">
      <label className="visually-hidden" htmlFor="cerca-amico">
        Nome utente da aggiungere
      </label>
      <input
        id="cerca-amico"
        type="text"
        value={name}
        onChange={(event) => setName(event.target.value)}
        placeholder="Cerca per nome utente"
        className="friends__input"
      />
      <Button type="submit" className="friends__button">
        Aggiungi
      </Button>
    </form>
  )

  return (
    <AppLayout activePage="friends">
      <div className="friends__column">
        <PageHeader title="Amici" subtitle={subtitle} />

        <div className="friends__column-2">
          <section className="friends__section">
            <h2 className="friends__heading">I tuoi amici ({friendCount})</h2>
            {addForm}
            {addOutcome && <Notice kind={addOutcome.kind}>{addOutcome.text}</Notice>}

            {/* 📱 Mobile: Friends / Requests tabs */}
            <div className="friends__box">
              <Tabs
                tabs={[
                  { id: 'friends', label: `Amici (${friendCount})`, path: '/friends' },
                  { id: 'richieste', label: `Richieste (${friendRequests.length})`, path: '/requests?tab=friendship' },
                ]}
                active="friends"
                label="Amici e richieste"
              />
            </div>

            {loading && <Skeleton className="friends__skeleton" />}
            {error && <ErrorMessage />}

            {/* null = the backend has no friend list yet */}
            {!loading && !error && friends === null && (
              <p className="friends__text">
                L’elenco degli amici arriverà presto. Intanto puoi aggiungere amici qui sopra e sfidarli da Gioca › Sfida un amico.
              </p>
            )}

            {friends?.length === 0 && (
              <div className="friends__column-3">
                <span aria-hidden="true" className="friends__label-2">
                  👥
                </span>
                <h3 className="friends__subheading">Non hai ancora amici</h3>
                <p>Scrivi il nome utente di un giocatore nel campo qui sopra e premi Aggiungi. Con gli amici puoi sfidarti e scambiare carte.</p>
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
                      onClick={() => setToDelete(friend)}
                      aria-label={`Elimina ${friend.name} dagli amici`}
                      className="friends__button-2"
                    >
                      <img src="/icons/trash.svg" alt="" className="friends__icon" />
                    </button>
                  </li>
                ))}
              </ul>
            )}
          </section>

          {/* 💻 Desktop: friend requests on the right */}
          <aside className="friends__aside">
            <h2 className="friends__heading-2">Richieste ({friendRequests.length})</h2>
            {actions.message && <Notice kind={actions.message.kind}>{actions.message.text}</Notice>}
            {friendRequests.length === 0 && <p>Nessuna richiesta di amicizia.</p>}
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

      {/* 9b · Remove friend */}
      {toDelete && (
        <Modal title={`Eliminare ${toDelete.name} dagli amici?`} onClose={closeDelete}>
          <p className="friends__text-2">
            Non potrete più sfidarvi né scambiarvi carte. Potrai inviargli di nuovo una richiesta.
          </p>
          <Button variant="destructive" onClick={remove}>
            Elimina amico
          </Button>
          <Button variant="secondary" onClick={closeDelete}>
            Annulla
          </Button>
        </Modal>
      )}
    </AppLayout>
  )
}
