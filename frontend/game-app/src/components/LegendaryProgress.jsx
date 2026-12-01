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
  const missing = total - packs
  // Creates a list [0, 1, 2, ... 9] to draw the notches
  const notches = Array.from({ length: total }, (_, i) => i)

  return (
    <div className="legendary-progress">
      <div className="legendary-progress__row">
        <p>★ Leggendaria garantita</p>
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

      <p className="legendary-progress__caption">
        Mancano {missing} buste alla prossima carta leggendaria garantita.
      </p>
    </div>
  )
}
