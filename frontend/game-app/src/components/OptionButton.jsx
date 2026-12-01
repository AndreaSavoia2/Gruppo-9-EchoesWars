import { Link } from 'react-router'
import './OptionButton.scss'

/**
 * Clickable row with icon, title, description and arrow (mobile version).
 *
 * @param {object} props - the component props
 * @param {string} props.path
 * @param {string} props.icon
 * @param {string} props.title
 * @param {string} props.description
 * @returns {JSX.Element}
 */
export default function OptionButton({ path, icon, title, description }) {
  return (
    <Link
      to={path}
      className="option-button"
    >
      <span className="option-button__label">
        <img src={icon} alt="" className="option-button__icon" />
      </span>
      <span className="option-button__label-2">
        <span className="option-button__label-3">{title}</span>
        <span className="option-button__label-4">{description}</span>
      </span>
      <img src="/icons/arrow-right.svg" alt="" className="option-button__icon-2" />
    </Link>
  )
}
