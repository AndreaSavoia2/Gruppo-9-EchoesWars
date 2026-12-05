import { Link } from 'react-router'
import AppLayout from '../components/AppLayout'
import PageHeader from '../components/PageHeader'
import OptionButton from '../components/OptionButton'
import { useLanguage } from '../i18n/LanguageContext'
import ModeCard from '../components/ModeCard'
import './HowToPlay.scss'

// The 2 game modes. The texts are translation keys, translated with t() when shown.
// On mobile the short description is used, on desktop the long one + the steps.
const mode = [
  {
    id: 'random',
    path: '/play/random',
    title: 'howToPlay.randomTitle',
    shortDescription: 'howToPlay.randomShort',
    description: 'howToPlay.randomDescription',
    mobileIcon: '/icons/random-match.svg',
    desktopIcon: '/icons/swords.svg',
    image: '/images/random-mode.png',
    steps: [
      'howToPlay.randomStep1',
      'howToPlay.randomStep2',
      'howToPlay.randomStep3',
    ],
    buttonText: 'howToPlay.randomButton',
  },
  {
    id: 'friend',
    path: '/play/friend',
    title: 'howToPlay.friendTitle',
    shortDescription: 'howToPlay.friendShort',
    description: 'howToPlay.friendDescription',
    mobileIcon: '/icons/add-friend.svg',
    desktopIcon: '/icons/add-friend.svg',
    image: '/images/desktop-background.png',
    steps: [
      'howToPlay.friendStep1',
      'howToPlay.friendStep2',
      'howToPlay.friendStep3',
    ],
    buttonText: 'howToPlay.friendButton',
  },
]

/**
 * "Come vuoi giocare?" (how do you want to play?) page: random match or challenge a friend.
 *
 * @returns {JSX.Element}
 */
export default function HowToPlay() {
  const { t } = useLanguage()
  return (
    <AppLayout activePage="play" mobileBackground="/images/play-background.png">
      <div className="how-to-play__column">
        <PageHeader title={t('howToPlay.howDoYouWant')} subtitle={t('howToPlay.firstChooseTheOpponent')}>
          {/* "‹ Home" link: desktop only (on mobile there is the bottom menu) */}
          <Link to="/" className="how-to-play__link">{t('howToPlay.home')}</Link>
        </PageHeader>

        {/* Mobile: compact rows */}
        <div className="how-to-play__column-2">
          {mode.map((m) => (
            <OptionButton
              key={m.id}
              path={m.path}
              icon={m.mobileIcon}
              title={t(m.title)}
              description={t(m.shortDescription)}
            />
          ))}
        </div>

        {/* Desktop: two big cards side by side */}
        <div className="how-to-play__box">
          {mode.map((m) => (
            <ModeCard
              key={m.id}
              path={m.path}
              image={m.image}
              icon={m.desktopIcon}
              title={t(m.title)}
              description={t(m.description)}
              steps={m.steps.map((step) => t(step))}
              buttonText={t(m.buttonText)}
            />
          ))}
        </div>
      </div>
    </AppLayout>
  )
}
