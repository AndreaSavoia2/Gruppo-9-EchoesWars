import { initials } from '../../utils/text'
import './InitialsAvatar.scss'

/**
 * Gold circle with the initials (e.g. "@lyra_eco" → "LE")
 *
 * @param {object} props - the component props
 * @param {string} props.name
 * @returns {JSX.Element}
 */
export default function InitialsAvatar({ name }) {
  return (
    <span aria-hidden="true" className="initials-avatar">
      {initials(name)}
    </span>
  )
}
