import { useLanguage } from '../../i18n/LanguageContext'
import Tabs from '../Tabs'

const tabs = [
  { id: 'cards', label: 'collectionTabs.cards', path: '/collection' },
  { id: 'decks', label: 'collectionTabs.decks', path: '/collection/decks' },
  { id: 'packs', label: 'collectionTabs.packs', path: '/collection/packs' },
]

/**
 * The 3 tabs at the top: Carte · Mazzi · Buste. "active" = the selected one.
 *
 * @param {object} props - the component props
 * @param {'cards'|'decks'|'packs'} props.active
 * @returns {JSX.Element}
 */
export default function CollectionTabs({ active }) {
  const { t } = useLanguage()
  // label of every tab: the key of the text (see i18n)
  const translated = tabs.map((tab) => ({ ...tab, label: t(tab.label) }))
  return <Tabs tabs={translated} active={active} label={t('collectionTabs.collectionSections')} />
}
