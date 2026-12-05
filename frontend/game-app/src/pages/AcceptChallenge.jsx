import { useNavigate, useParams, useSearchParams } from 'react-router'
import DeckPicker from '../components/DeckPicker'
import { useLanguage } from '../i18n/LanguageContext'
import { acceptChallenge } from '../api/challenges'

/**
 * /requests/:id/deck — you accepted a challenge: choose the deck and the match starts
 *
 * @returns {JSX.Element}
 */
export default function AcceptChallenge() {
  const { t } = useLanguage()
  const { id } = useParams()
  const [params] = useSearchParams()
  const navigate = useNavigate()
  const challenger = params.get('from') ?? t('common.yourFriend')

  /** Accepts the challenge with the chosen deck and opens the match. */
  async function start(deck) {
    const { matchId } = await acceptChallenge(id, deck.id)
    navigate(`/match/${matchId}`, { state: { isNew: true } })
  }

  return (
    <DeckPicker
      subtitle={t('acceptChallenge.youAcceptedSChallenge', { challenger })}
      mobileNotice={t('acceptChallenge.youAcceptedSChallenge2', { challenger })}
      back={{ path: '/requests', text: t('acceptChallenge.requests'), mobileText: t('acceptChallenge.requests') }}
      buttonText={t('acceptChallenge.startTheMatch')}
      onConfirm={start}
    />
  )
}
