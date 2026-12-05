import { useNavigate } from 'react-router'
import DeckPicker from '../components/DeckPicker'
import { useLanguage } from '../i18n/LanguageContext'
import { getCurrentSearch, startRandomMatch } from '../api/matches'

/**
 * Random match → choose the deck → the match starts
 *
 * @returns {JSX.Element}
 */
export default function ChooseRandomDeck() {
  const { t } = useLanguage()
  const navigate = useNavigate()

  /**
   * Starts the search for a random opponent with the chosen deck.
   * 409 = a search is already running (e.g. "Annulla" could not stop it):
   * instead of an error, the user goes back to that search and does not lose the match.
   * @param {{ id: number }} deck
   * @returns {Promise<void>}
   */
  async function beginMatch(deck) {
    let search
    try {
      search = await startRandomMatch(deck.id)
    } catch (err) {
      if (err.status !== 409) throw err
      search = await getCurrentSearch()
    }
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
