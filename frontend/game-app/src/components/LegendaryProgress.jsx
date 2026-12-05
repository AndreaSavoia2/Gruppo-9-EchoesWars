import { useLanguage } from '../i18n/LanguageContext'
import './LegendaryProgress.scss'

/**
 * "Leggendaria garantita" (guaranteed legendary) counter: 10 notches = 10 packs.
 *
 * @param {object} props - the component props
 * @param {number} props.packs - packs opened in the current cycle
 * @param {number} props.total - packs needed for the guaranteed legendary
 * @returns {JSX.Element}
 */
export default function LegendaryProgress({ packs, total }) {
  const { t } = useLanguage()
  const missing = total - packs
  // Creates a list [0, 1, 2, ... 9] to draw the notches
  const notches = Array.from({ length: total }, (_, i) => i)

  return (
    <div className="legendary-progress">
      <div className="legendary-progress__row">
        <p>{t('legendaryProgress.guaranteedLegendary')}</p>
        <p className="legendary-progress__text">
          {packs}/{total}
        </p>
      </div>

      <div className="legendary-progress__row-2" aria-hidden="true">
        {notches.map((i) => (
          <div
            key={i}
            className={`legendary-progress__box ${i < packs ? 'legendary-progress__box--on' : 'legendary-progress__box--off'}`}
          />
        ))}
      </div>

      <p className="legendary-progress__caption">{t('legendaryProgress.packsLeftUntilThe', { missing })}</p>
    </div>
  )
}
