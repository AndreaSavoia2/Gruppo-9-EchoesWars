import { Link } from 'react-router'
import AppLayout from '../components/AppLayout'
import { useLanguage } from '../i18n/LanguageContext'
import PageHeader from '../components/PageHeader'
import './ComingSoonPage.scss'

/**
 * Temporary page for the links to screens that are not done yet.
 * When we create the real page, we add its <Route> in App.jsx.
 *
 * @returns {JSX.Element}
 */
export default function ComingSoonPage() {
  const { t } = useLanguage()
  return (
    <AppLayout>
      <PageHeader title={t('comingSoonPage.comingSoon')} subtitle={t('comingSoonPage.thisPageHasNot')}>
        <Link to="/" className="coming-soon-page__link">{t('comingSoonPage.backToHome')}</Link>
      </PageHeader>
    </AppLayout>
  )
}
