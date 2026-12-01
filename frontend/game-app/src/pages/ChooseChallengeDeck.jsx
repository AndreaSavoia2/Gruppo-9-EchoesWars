import { useNavigate, useParams, useSearchParams } from 'react-router'
import DeckPicker from '../components/DeckPicker'
import { sendChallenge } from '../api/challenges'

/**
 * A2 / DA2 · /play/friend/:userId?name=@kael — choose the deck and send the challenge.
 * (The backend wants the deck together with the challenge.)
 *
 * @returns {JSX.Element}
 */
export default function ChooseChallengeDeck() {
  const { userId } = useParams()
  const [params] = useSearchParams()
  const navigate = useNavigate()
  const friendName = params.get('name') ?? 'il tuo amico'

  /** Sends the challenge with the chosen deck, then the "waiting" screen. */
  async function confirm(deck) {
    const challenge = await sendChallenge(userId, deck.id)
    navigate(`/challenge/${challenge.id}`, { replace: true })
  }

  return (
    <DeckPicker
      subtitle={`Scegli il mazzo per sfidare ${friendName}: la partita parte quando accetta.`}
      mobileNotice={`Scegli il mazzo per sfidare ${friendName}.`}
      back={{ path: '/play/friend', text: 'Amici', mobileText: 'Amici' }}
      buttonText="Invia la sfida"
      onConfirm={confirm}
    />
  )
}
