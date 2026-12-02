import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router'
import AppLayout from '../components/AppLayout'
import PageHeader from '../components/PageHeader'
import Button from '../components/Button'
import Skeleton from '../components/Skeleton'
import ErrorMessage from '../components/ErrorMessage'
import LegendaryProgress from '../components/LegendaryProgress'
import CollectionTabs from '../components/collection/CollectionTabs'
import PackOpening from '../components/packs/PackOpening'
import { useLanguage } from '../i18n/LanguageContext'
import { openPacks, getPacks } from '../api/packs'
import './Packs.scss'

/**
 * /collection/packs — the packs to open
 *
 * @returns {JSX.Element}
 */
export default function Packs() {
  const { t } = useLanguage()
  const navigate = useNavigate()
  const [data, setData] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)

  /** Downloads the packs to open. It is called when the page opens and after opening packs. */
  async function load() {
    try {
      setData(await getPacks())
      setError(null)
    } catch (err) {
      setError(err)
    } finally {
      setLoading(false)
    }
  }

  // [] = only once, when the page opens
  useEffect(() => {
    load()
  }, [])
  const [opening, setOpening] = useState(null) // the result to show in the animation
  const [sending, setSending] = useState({ inProgress: false, error: null })

  /** Opens the packs and shows the animation. */
  async function openPack(amount) {
    setSending({ inProgress: true, error: null })
    try {
      const result = await openPacks(amount)
      setOpening(result)
      setSending({ inProgress: false, error: null })
      load() // refreshes the number of packs and the legendary
    } catch {
      setSending({ inProgress: false, error: t('packs.openFailed') })
    }
  }

  const availableItems = data?.availableItems ?? 0

  return (
    <AppLayout activePage="collection" mobileBackground="/images/packs-background.png" desktopBackground="/images/collection-background.png">
      <div className="packs__column">
        <div className="packs__box">
          <PageHeader
            title={t('packs.collection')}
            subtitle={data ? (availableItems === 0 ? t('packs.youHaveNoPacks') : t('packs.youHavePacksTo', { availableItems })) : ' '}
          />
        </div>

        <div className="packs__box-2">
          <CollectionTabs active="packs" />
        </div>

        {loading && <Skeleton className="packs__skeleton" />}
        {error && <ErrorMessage />}

        {data && (
          <div className="packs__column-2">
            {/* Pack in the foreground with the number */}
            <div className="packs__box-3">
              <img
                src="/images/pack.png"
                alt={t('packs.echoesWarPack')}
                className={`packs__image ${availableItems === 0 ? 'packs__image--no-available-items' : ''}`}
              />
              {availableItems > 0 && (
                <span className="packs__label">
                  ×{availableItems}
                  <span className="visually-hidden">{t('packs.packs')}</span>
                </span>
              )}
            </div>

            <div className="packs__box-4">
              <LegendaryProgress packs={data.legendary.packs} total={data.legendary.total} />
            </div>

            <Button onClick={() => openPack(1)} disabled={availableItems === 0 || sending.inProgress}>
              {sending.inProgress ? t('packs.opening') : t('packs.openPack')}
            </Button>
            {availableItems > 1 && (
              <Button variant="secondary" onClick={() => openPack(availableItems)} disabled={sending.inProgress}>{t('packs.openAll', { availableItems })}</Button>
            )}
            {sending.error && <ErrorMessage text={sending.error} />}
          </div>
        )}
      </div>

      {opening && (
        <PackOpening
          cardList={opening.cardList}
          summary={opening.summary}
          onDone={() => navigate('/collection')}
        />
      )}
    </AppLayout>
  )
}
