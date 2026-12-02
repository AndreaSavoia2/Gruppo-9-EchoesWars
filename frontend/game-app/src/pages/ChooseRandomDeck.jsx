import { useNavigate } from 'react-router'
import DeckPicker from '../components/DeckPicker'
import { useLanguage } from '../i18n/LanguageContext'
import { startRandomMatch } from '../api/matches'

/**
 * Random match → choose the deck → the match starts
 *
 * @returns {JSX.Element}
 */
export default function ChooseRandomDeck() {
  const { t } = useLanguage()
  const navigate = useNavigate()

  /** Starts the search for a random opponent with the chosen deck. */
  async function beginMatch(deck) {
    const search = await startRandomMatch(deck.id)
    // Go to the "Cerchiamo un avversario" (looking for an opponent) screen of this search
    navigate(`/play/search/${search.id}`)
  }

  return (
    <DeckPicker
      subtitle={t('chooseRandomDeck.randomMatchChooseWhich')}
      back={{ path: '/play', text: t('chooseRandomDeck.howDoYouWant') }}
      buttonText={t('chooseRandomDeck.startTheMatch')}
      onConfirm={beginMatch}
    />
  )
}
