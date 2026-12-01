import { Link } from 'react-router'
import AppLayout from '../components/AppLayout'
import PageHeader from '../components/PageHeader'
import Notice from '../components/Notice'
import SelectableRow from '../components/SelectableRow'
import { LANGUAGES } from '../utils/language'
import { useLanguage } from '../i18n/LanguageContext'
import './Language.scss'

/**
 * /profile/language · Language choice (Italian or English).
 * The choice is saved straight away and the whole app changes language at once.
 *
 * @returns {JSX.Element}
 */
export default function Language() {
  const { t, language, changeLanguage } = useLanguage()
  const chosen = LANGUAGES.find((item) => item.code === language)

  return (
    <AppLayout mobileBackground={null}>
      <div className="language__column">
        <PageHeader title={t('language.title')} subtitle={t('language.subtitle')} />
        <Link to="/profile" className="language__link">
          {t('language.back')}
        </Link>

        <ul className="language__list">
          {LANGUAGES.map((item) => (
            <li key={item.code}>
              <SelectableRow
                title={item.originalName}
                detail={language === item.code ? t('language.inUse') : item.code.toUpperCase()}
                selected={language === item.code}
                onChoose={() => changeLanguage(item.code)}
                icon="/icons/globe.svg"
              />
            </li>
          ))}
        </ul>

        {/* aria-live: the screen reader announces the language as soon as it changes */}
        <p aria-live="polite" className="visually-hidden">
          {t('language.chosen', { name: chosen?.originalName })}
        </p>

        {language !== 'it' && (
          <Notice kind="info" icon="🌍">
            {t('language.partial')}
          </Notice>
        )}
      </div>
    </AppLayout>
  )
}
