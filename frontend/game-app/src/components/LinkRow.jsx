import { Link } from 'react-router'
import './LinkRow.scss'

/**
 * Clickable Profile row: icon in a gold square, title, detail, arrow.
 *
 * @param {object} props - the component props
 * @param {string} props.path
 * @param {string} props.icon
 * @param {string} props.title
 * @param {string} props.detail
 * @returns {JSX.Element}
 */
export default function LinkRow({ path, icon, title, detail }) {
  return (
    <Link
      to={path}
      className="link-row"
    >
      <span className="link-row__label">
        <img src={icon} alt="" className="link-row__icon" />
      </span>
      <span className="link-row__label-2">
        <span className="link-row__label-3">{title}</span>
        <span className="link-row__label-4">{detail}</span>
      </span>
      <img src="/icons/arrow-right.svg" alt="" className="link-row__icon-2" />
    </Link>
  )
}
