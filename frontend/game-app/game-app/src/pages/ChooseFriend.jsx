import { useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router'
import AppLayout from '../components/AppLayout'
import PageHeader from '../components/PageHeader'
import Button from '../components/Button'
import SelectableRow from '../components/SelectableRow'
import ErrorMessage from '../components/ErrorMessage'
import { useLanguage } from '../i18n/LanguageContext'
import { searchUsers } from '../api/friends'
import './ChooseFriend.scss'

const WAIT_MS = 400 // pause after the last key before searching (so we do not search at every letter)

/**
 * /play/friend — choose which friend to challenge.
 * The backend has no friend list yet: you search the friend by username.
 * If they are not your friend, the backend refuses the challenge and the deck page says why.
 *
 * @returns {JSX.Element}
 */
export default function ChooseFriend() {
  const { t } = useLanguage()
  const navigate = useNavigate()
  const [text, setText] = useState('')
  const [users, setUsers] = useState(null)
  const [error, setError] = useState(null)
  const [chosen, setChosen] = useState(null) // { id, name }

  /** Searches the users whose name contains the text */
  async function search(value) {
    try {
      setUsers(await searchUsers(value))
      setError(null)
    } catch (err) {
      setError(err)
    }
  }

  // [text] = again every time the text changes, but only after a short pause
  useEffect(() => {
    const value = text.trim().replace(/^@/, '')
    if (value.length < 2) {
      setUsers(null)
      return
    }
    const timer = setTimeout(() => search(value), WAIT_MS)
    return () => clearTimeout(timer) // a new letter cancels the previous search
  }, [text])

  /** Next step: the deck choice. The challenge is sent from there. */
  const next = () => navigate(`/play/friend/${chosen.id}?name=${encodeURIComponent(chosen.name)}`)

  return (
    <AppLayout activePage="play" mobileBackground="/images/play-background.png">
      <div className="choose-friend__column">
        <PageHeader title={t('chooseFriend.challengeAFriend')} subtitle={t('chooseFriend.searchTheFriendTo')}>
          <Link to="/play" className="choose-friend__link">{t('chooseFriend.howDoYouWant')}</Link>
        </PageHeader>

        <section className="choose-friend__section">
          <label htmlFor="search-friend" className="choose-friend__label">{t('chooseFriend.username')}</label>
          <input
            id="search-friend"
            type="text"
            value={text}
            onChange={(event) => setText(event.target.value)}
            placeholder={t('chooseFriend.eGKael')}
            autoComplete="off"
            className="choose-friend__input"
          />

          {error && <ErrorMessage />}
          {users?.length === 0 && <p>{t('chooseFriend.noPlayerWithThis')}</p>}

          {users?.length > 0 && (
            <ul className="choose-friend__list">
              {users.map((user) => (
                <li key={user.id}>
                  <SelectableRow
                    title={user.name}
                    detail={t('chooseFriend.onlyFriendsCanBe')}
                    desktopIcon="/icons/swords.svg"
                    selected={user.id === chosen?.id}
                    onChoose={() => setChosen(user)}
                  />
                </li>
              ))}
            </ul>
          )}
        </section>

        <Button onClick={next} disabled={!chosen} className="choose-friend__button">
          {chosen ? t('chooseFriend.chooseTheDeckTo', { name: chosen.name }) : t('chooseFriend.chooseAFriend')}
        </Button>
      </div>
    </AppLayout>
  )
}
