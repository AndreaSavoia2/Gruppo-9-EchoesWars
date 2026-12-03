import { useState } from 'react'
import { Link, useNavigate } from 'react-router'
import AppLayout from '../components/AppLayout'
import PageHeader from '../components/PageHeader'
import Button from '../components/Button'
import FriendPicker from '../components/friends/FriendPicker'
import { useLanguage } from '../i18n/LanguageContext'
import './ChooseFriend.scss'

/**
 * /play/friend · Choose which friend to challenge (from the list of your friends).
 *
 * @returns {JSX.Element}
 */
export default function ChooseFriend() {
  const { t } = useLanguage()
  const navigate = useNavigate()
  const [chosen, setChosen] = useState(null) // { id, name }

  /** Next step: the deck choice. The challenge is sent from there. */
  const next = () => navigate(`/play/friend/${chosen.id}?name=${encodeURIComponent(chosen.name)}`)

  return (
    <AppLayout activePage="play" mobileBackground="/images/play-background.png">
      <div className="choose-friend__column">
        <PageHeader title={t('chooseFriend.challengeAFriend')} subtitle={t('chooseFriend.searchTheFriendTo')}>
          <Link to="/play" className="choose-friend__link">{t('chooseFriend.howDoYouWant')}</Link>
        </PageHeader>

        <section className="choose-friend__section">
          <FriendPicker id="search-friend" selected={chosen} onChoose={setChosen} desktopIcon="/icons/swords.svg" />
        </section>

        <Button onClick={next} disabled={!chosen} className="choose-friend__button">
          {chosen ? t('chooseFriend.chooseTheDeckTo', { name: chosen.name }) : t('chooseFriend.chooseAFriend')}
        </Button>
      </div>
    </AppLayout>
  )
}
