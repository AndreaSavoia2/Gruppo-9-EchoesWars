import Matchup from './Matchup'
import { initials } from '../../utils/text'
import './Simulation.scss'

/**
 * G4 / DG3 · "Stiamo simulando la partita" (simulating the match): YOU against the opponent.
 *
 * @param {object} props - the component props
 * @param {object} props.match
 * @returns {JSX.Element}
 */
export default function Simulation({ match }) {
  return (
    <div className="simulation" aria-live="polite">
      <div className="simulation__column">
        <h1 className="simulation__title">Stiamo simulando la partita</h1>
        <p>
          {match.myDeck} contro il mazzo di {match.opponent.name}. Ci vogliono pochi secondi: non devi fare
          nulla.
          <span className="simulation__label"> Il risultato arriva anche se chiudi l’app.</span>
        </p>
      </div>

      <div className="simulation__box">
        <Matchup opponentInitials={initials(match.opponent.name)} />
      </div>
    </div>
  )
}
