import { useNavigate } from 'react-router'
import DeckPicker from '../components/DeckPicker'
import { startRandomMatch } from '../api/matches'

/**
 * G3 / DG2 · Random match → choose the deck → the match starts
 *
 * @returns {JSX.Element}
 */
export default function ChooseRandomDeck() {
  const navigate = useNavigate()

  /** Starts the search for a random opponent with the chosen deck. */
  async function beginMatch(deck) {
    const search = await startRandomMatch(deck.id)
    // Go to the "Cerchiamo un avversario" (looking for an opponent) screen of this search
    navigate(`/play/search/${search.id}`)
  }

  return (
    <DeckPicker
      subtitle="Partita casuale · scegli con quale mazzo giocare."
      back={{ path: '/play', text: 'Come vuoi giocare?' }}
      buttonText="Inizia la partita"
      onConfirm={beginMatch}
    />
  )
}
