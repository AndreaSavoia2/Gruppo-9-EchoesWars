import { useLanguage } from '../i18n/LanguageContext'
import { Link } from 'react-router'
import './ModeCard.scss'

/**
 * Big card to choose the game mode (desktop version):
 * image, icon + title, description, 3 numbered steps, button.
 *
 * @param {object} props - the component props
 * @param {string} props.path
 * @param {string} props.image
 * @param {string} props.icon
 * @param {string} props.title
 * @param {string} props.description
 * @param {string[]} props.steps
 * @param {string} props.buttonText
 * @returns {JSX.Element}
 */
export default function ModeCard({ path, image, icon, title, description, steps, buttonText }) {
  const { t } = useLanguage()
  return (
    <Link
      to={path}
      className="mode-card group"
    >
      <img src={image} alt="" className="mode-card__image" />

      <div className="mode-card__column">
        <div className="mode-card__row">
          <span className="mode-card__label">
            <img src={icon} alt="" className="mode-card__icon" />
          </span>
          <h2 className="mode-card__heading">{title}</h2>
        </div>

        <p className="mode-card__text">{description}</p>

        <hr className="mode-card__hr" />

        <p className="mode-card__text-2">{t('modeCard.howItWorks')}</p>

        {/* <ol> = numbered list: we draw the numbers ourselves inside the small circles */}
        <ol className="mode-card__list">
          {steps.map((step, index) => (
            <li key={step} className="mode-card__item">
              <span className="mode-card__label-2">
                {index + 1}
              </span>
              {step}
            </li>
          ))}
        </ol>

        {/* It looks like a button, but it is part of the link: the whole card is clickable */}
        <span className="mode-card__label-3">
          {buttonText}
        </span>
      </div>
    </Link>
  )
}
