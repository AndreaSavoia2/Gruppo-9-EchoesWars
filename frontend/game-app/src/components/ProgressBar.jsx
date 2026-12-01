import './ProgressBar.scss'

/**
 * Progress bar (from the Figma "App/Barra progresso") with the value written next to it (e.g. 1/2).
 *
 * @param {object} props - the component props
 * @param {number} props.progress
 * @param {number} props.total
 * @returns {JSX.Element}
 */
export default function ProgressBar({ progress, total }) {
  const percent = Math.min(100, (progress / total) * 100)
  return (
    <div className="progress-bar">
      <div
        role="progressbar"
        aria-valuenow={progress}
        aria-valuemin={0}
        aria-valuemax={total}
        className="progress-bar__box"
      >
        <div className="progress-bar__box-2" style={{ width: `${percent}%` }} />
      </div>
      <span className="progress-bar__label">
        {progress}/{total}
      </span>
    </div>
  )
}
