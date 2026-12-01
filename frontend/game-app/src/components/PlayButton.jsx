import { Link } from 'react-router'
import './PlayButton.scss'

/**
 * The big PLAY button: goes to the game mode choice (/play).
 * On desktop it has a very light decorative image behind.
 *
 * @param {object} props - the component props
 * @param {string} [props.className='']
 * @returns {JSX.Element}
 */
export default function PlayButton({ className = '' }) {
  return (
    <Link
      to="/play"
      className={`play-button ${className}`}
    >
      <img
        src="/images/play-card.png"
        alt=""
        className="play-button__image"
      />
      {/* "relative" puts the texts ABOVE the image */}
      <span className="play-button__label">GIOCA</span>
      <span className="play-button__label-2">Scegli lo sfidante e il mazzo</span>
    </Link>
  )
}
