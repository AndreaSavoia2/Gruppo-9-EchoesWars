import { useNavigate, useParams, useSearchParams } from 'react-router'
import DeckPicker from '../components/DeckPicker'
import { useLanguage } from '../i18n/LanguageContext'
import { sendChallenge } from '../api/challenges'

/**
 * /play/friend/:userId?name=@kael — choose the deck and send the challenge.
 * (The backend wants the deck together with the challenge.)
 *
 * @returns {JSX.Element}
 */
export default function ChooseChallengeDeck() {
  const { t } = useLanguage()
  const { userId } = useParams()
  const [params] = useSearchParams()
  const navigate = useNavigate()
  const friendName = params.get('name') ?? t('common.yourFriend')

  /** Sends the challenge with the chosen deck, then the "waiting" screen. */
  async function confirm(deck) {
    const challenge = await sendChallenge(userId, deck.id)
    navigate(`/challenge/${challenge.id}`, { replace: true })
  }

  return (
    <DeckPicker
      subtitle={t('chooseChallengeDeck.chooseTheDeckTo', { friendName })}
      mobileNotice={t('chooseChallengeDeck.chooseTheDeckTo2', { friendName })}
      back={{ path: '/play/friend', text: t('chooseChallengeDeck.friends'), mobileText: t('chooseChallengeDeck.friends') }}
      buttonText={t('chooseChallengeDeck.sendTheChallenge')}
      onConfirm={confirm}
    />
  )
}
