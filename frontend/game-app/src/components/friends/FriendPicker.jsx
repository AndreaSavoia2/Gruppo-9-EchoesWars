import { useEffect, useState } from 'react'
import { Link } from 'react-router'
import SelectableRow from '../SelectableRow'
import Skeleton from '../Skeleton'
import ErrorMessage from '../ErrorMessage'
import { useLanguage } from '../../i18n/LanguageContext'
import { getFriendList } from '../../api/friends'
import './FriendPicker.scss'

/**
 * List of your friends to choose one (challenge, trade).
 * The text field filters the list by name: e.g. "ka" keeps @kael and @kayla.
 * No friends → a link to the Friends page.
 *
 * @param {object} props - the component props
 * @param {string} props.id - id of the text field (unique in the page)
 * @param {{ id: string, name: string }|null} props.selected - the chosen friend
 * @param {Function} props.onChoose - called with the chosen friend
 * @param {string} [props.detail] - small text under every name
 * @param {string} [props.desktopIcon] - icon of the rows on desktop
 * @returns {JSX.Element}
 */
export default function FriendPicker({ id, selected, onChoose, detail, desktopIcon }) {
  const { t } = useLanguage()
  const [friends, setFriends] = useState(null)
  const [error, setError] = useState(null)
  const [text, setText] = useState('')

  // [] = only once, when the component opens
  useEffect(() => {
    getFriendList().then(setFriends).catch(setError)
  }, [])

  if (error) return <ErrorMessage />
  if (!friends) return <Skeleton className="friend-picker__skeleton" />

  if (friends.length === 0) {
    return (
      <p>
        {t('friendPicker.noFriends')}{' '}
        <Link to="/friends" className="friend-picker__link">{t('friendPicker.toFriends')}</Link>
      </p>
    )
  }

  // Only the friends whose name contains the text (without "@", upper or lower case)
  const filter = text.trim().replace(/^@/, '').toLowerCase()
  const shown = friends.filter((friend) => friend.name.toLowerCase().includes(filter))

  return (
    <div className="friend-picker">
      <label htmlFor={id} className="friend-picker__label">{t('friendPicker.search')}</label>
      <input
        id={id}
        type="search"
        value={text}
        onChange={(event) => setText(event.target.value)}
        placeholder={t('friendPicker.placeholder')}
        autoComplete="off"
        className="friend-picker__input"
      />
      {shown.length === 0 && <p>{t('friendPicker.noMatch')}</p>}
      <ul className="friend-picker__list">
        {shown.map((friend) => (
          <li key={friend.id}>
            <SelectableRow
              title={friend.name}
              detail={detail}
              desktopIcon={desktopIcon}
              selected={friend.id === selected?.id}
              onChoose={() => onChoose(friend)}
            />
          </li>
        ))}
      </ul>
    </div>
  )
}
