import { Link } from 'react-router'
import './Chip.scss'

/**
 * Small rounded button (Requests, Missions, History).
 * notification = true → shows the purple dot at the top right.
 *
 * @param {object} props - the component props
 * @param {string} props.text
 * @param {string} props.path
 * @param {boolean} [props.notification=false]
 * @returns {JSX.Element}
 */
export default function Chip({ text, path, notification = false }) {
  return (
    <Link
      to={path}
      className="chip"
    >
      {text}
      {notification && (
        <>
          <img src="/icons/notification-dot.svg" alt="" className="chip__icon" />
          <span className="visually-hidden"> (novità)</span>
        </>
      )}
    </Link>
  )
}
