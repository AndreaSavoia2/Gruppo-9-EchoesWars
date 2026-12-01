import { useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router'
import AppLayout from '../components/AppLayout'
import PageHeader from '../components/PageHeader'
import Notice from '../components/Notice'
import Button from '../components/Button'
import Skeleton from '../components/Skeleton'
import ErrorMessage from '../components/ErrorMessage'
import { useUser } from '../context/UserContext'
import { getAvatar, saveAvatar } from '../api/profile'
import './EditAvatar.scss'

/**
 * 11b / D11b · /profile/avatar
 *
 * @returns {JSX.Element}
 */
export default function EditAvatar() {
  const navigate = useNavigate()
  const [avatar, setAvatar] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)

  /** Downloads the list of avatars */
  async function load() {
    try {
      setAvatar(await getAvatar())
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
  const { reload: reloadUser } = useUser()
  const [selectedId, setSelectedId] = useState(null) // null = you have not touched anything yet
  const [saving, setSaving] = useState({ inProgress: false, error: null })

  const inUse = avatar?.find((a) => a.inUse)?.id
  const selected = selectedId ?? inUse

  /** Saves the chosen avatar. */
  async function save() {
    setSaving({ inProgress: true, error: null })
    try {
      await saveAvatar(selected)
      reloadUser() // the new avatar appears straight away in the top bar
      navigate('/profile')
    } catch {
      setSaving({ inProgress: false, error: 'Salvataggio non riuscito. Riprova.' })
    }
  }

  return (
    <AppLayout mobileBackground={null}>
      <div className="edit-avatar__column">
        <PageHeader title="Modifica avatar" subtitle="Scegli l’immagine che vedi in alto, accanto al tuo nome." />
        <Link to="/profile" className="edit-avatar__link">
          ‹ Profilo
        </Link>

        {loading && <Skeleton className="edit-avatar__skeleton" />}
        {error && <ErrorMessage />}

        {avatar && (
          <>
            <ul className="edit-avatar__list">
              {avatar.map((entry) => {
                const chosenOne = entry.id === selected
                return (
                  <li key={entry.id}>
                    <button
                      type="button"
                      onClick={() => setSelectedId(entry.id)}
                      disabled={!entry.available}
                      aria-pressed={chosenOne}
                      className="edit-avatar__button"
                    >
                      <span
                        className={`edit-avatar__label ${
                          chosenOne ? 'edit-avatar__label--chosen-one' : 'edit-avatar__label--not-chosen-one'
                        } ${entry.available ? 'edit-avatar__label--available' : 'edit-avatar__label--not-available'}`}
                      >
                        {entry.image && entry.available && <img src={entry.image} alt="" className="edit-avatar__icon" />}
                        {!entry.available && (
                          <span aria-hidden="true" className="edit-avatar__title">
                            🔒
                          </span>
                        )}
                        {chosenOne && (
                          <span aria-hidden="true" className="edit-avatar__label-2">
                            ✓
                          </span>
                        )}
                      </span>
                      <span className="edit-avatar__label-3">{entry.name}</span>
                      <span className="edit-avatar__label-4">
                        {chosenOne ? '✓ In uso' : entry.available ? 'Disponibile' : entry.unlock}
                      </span>
                    </button>
                  </li>
                )
              })}
            </ul>

            <Notice kind="info" icon="🔒">
              Gli avatar bloccati si sbloccano con gli accessi consecutivi e le Prove degli Echi.
            </Notice>
            <Button onClick={save} disabled={selected === inUse || saving.inProgress} className="edit-avatar__button-2">
              {saving.inProgress ? 'Salvataggio…' : 'Salva avatar'}
            </Button>
            {saving.error && <ErrorMessage text={saving.error} />}
          </>
        )}
      </div>
    </AppLayout>
  )
}
