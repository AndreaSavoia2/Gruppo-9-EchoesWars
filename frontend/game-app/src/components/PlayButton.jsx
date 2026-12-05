import { useLanguage } from '../i18n/LanguageContext'
import { Link } from 'react-router'
import './PlayButton.scss'

/**
 * The PLAY button of the Home: goes to the game mode choice (/play).
 * A big box with the look of the gold button of the website: the .gold-button class
 * (styles/main.scss) uses the gold-button mixin of shared; PlayButton.scss makes it big
 * and puts the explanation under "Gioca".
 *
 * @param {object} props - the component props
 * @param {string} [props.className='']
 * @returns {JSX.Element}
 */
export default function PlayButton({ className = '' }) {
  const { t } = useLanguage()
  return (
    // The explanation is inside the link: the screen reader reads "Gioca, Scegli lo sfidante e il mazzo"
    <Link to="/play" className={`gold-button play-button ${className}`}>
      <span className="play-button__label">{t('playButton.play')}</span>
      <span className="play-button__hint">{t('playButton.chooseTheOpponentAnd')}</span>
    </Link>
  )
}
