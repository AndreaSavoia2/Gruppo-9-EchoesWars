import { useLanguage } from '../i18n/LanguageContext'
import ProgressBar from './ProgressBar'
import './MissionRow.scss'

/**
 * An "Echo Trial" (mission) row.
 * States: In progress · Completed (green ✓).
 * The Claim button appears only if onClaim is passed (today the backend gives the credits by itself).
 *
 * @param {object} props - the component props
 * @param {string} props.title
 * @param {string} props.reward
 * @param {number} props.progress
 * @param {number} props.total
 * @param {boolean} [props.claimed=false]
 * @param {Function} [props.onClaim]
 * @param {boolean} [props.inProgress=false]
 * @returns {JSX.Element}
 */
export default function MissionRow({ title, reward, progress, total, claimed = false, onClaim, inProgress = false }) {
  const { t } = useLanguage()
  const completed = progress >= total
  return (
    <div
      className={`mission-row ${
        claimed ? 'mission-row--claimed' : 'mission-row--not-claimed'
      }`}
    >
      <div className="mission-row__column">
        <p className="mission-row__text">{title}</p>
        <p className="mission-row__caption">{t('missionRow.reward', { reward })}</p>
        <ProgressBar progress={progress} total={total} />
      </div>
      {claimed && <span className="mission-row__label">{t('missionRow.completed')}</span>}
      {completed && !claimed && onClaim && (
        <button
          type="button"
          onClick={onClaim}
          disabled={inProgress}
          className="mission-row__button"
        >{t('missionRow.claim')}</button>
      )}
    </div>
  )
}
