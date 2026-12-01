import { useEffect, useState } from 'react'
import AppLayout from '../components/AppLayout'
import PageHeader from '../components/PageHeader'
import Notice from '../components/Notice'
import Button, { LinkButton } from '../components/Button'
import Skeleton from '../components/Skeleton'
import ErrorMessage from '../components/ErrorMessage'
import LegendaryProgress from '../components/LegendaryProgress'
import { useUser } from '../context/UserContext'
import { buy, getShop } from '../api/shop'
import './Shop.scss'

const count = new Intl.NumberFormat('it-IT', { useGrouping: 'always' })

/**
 * 7 / D7 · /shop
 *
 * @returns {JSX.Element}
 */
export default function Shop() {
  const [data, setData] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)

  /** Downloads the shop products. It is called again after a purchase. */
  async function load() {
    try {
      setData(await getShop())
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
  const { data: user, reload: reloadUser } = useUser()
  const [purchase, setPurchase] = useState({ inProgress: null, outcome: null })

  /** Buys a product and shows the outcome. */
  async function buyProduct(product) {
    setPurchase({ inProgress: product.id, outcome: null })
    try {
      await buy(product.id)
      setPurchase({ inProgress: null, outcome: { kind: 'success', text: `Hai comprato: ${product.name}. La trovi in Collezione › Buste.` } })
      load()
      reloadUser() // the credits at the top go down
    } catch {
      setPurchase({ inProgress: null, outcome: { kind: 'error', text: 'Acquisto non riuscito. Riprova.' } })
    }
  }

  const credits = user?.credits

  return (
    <AppLayout activePage="shop" desktopBackground="/images/shop-background-desktop.png">
      <div className="shop__column">
        <PageHeader title="Negozio" subtitle="Spendi i crediti che guadagni giocando." />

        {loading && <Skeleton className="shop__skeleton" />}
        {error && <ErrorMessage />}

        {data && (
          <div className="shop__column-2">
            {/* The credit: on mobile at the top, on desktop in the right column */}
            <div className="shop__box">
              <CreditInfo credits={credits} rules={data.creditRules} />
            </div>

            <div className="shop__column-3">
              {purchase.outcome && <Notice kind={purchase.outcome.kind}>{purchase.outcome.text}</Notice>}
              {data.products.map((product) => {
                const enough = credits === undefined || credits >= product.price
                return (
                  <article
                    key={product.id}
                    className="shop__card"
                  >
                    <img src={product.image} alt="" className="shop__image" />
                    <div className="shop__column-4">
                      <h2 className="shop__heading">{product.name}</h2>
                      <p className="shop__caption">
                        {product.description}
                        {product.detail && <span className="shop__label"> ({product.detail}).</span>}
                      </p>
                      <p className="shop__text">
                        {count.format(product.price)} crediti
                      </p>
                      <Button
                        onClick={() => buyProduct(product)}
                        disabled={!enough || purchase.inProgress === product.id}
                        className="shop__button"
                      >
                        {!enough ? 'Crediti insufficienti' : purchase.inProgress === product.id ? 'Acquisto…' : (
                          <>
                            Compra<span className="shop__label-2">&nbsp;per {count.format(product.price)} crediti</span>
                          </>
                        )}
                      </Button>
                    </div>
                  </article>
                )
              })}
              <div className="shop__box-2">
                <LegendaryProgress packs={data.legendary.packs} total={data.legendary.total} />
              </div>
            </div>

            {/* 💻 Desktop: right column */}
            <aside className="shop__aside">
              <CreditInfo credits={credits} rules={data.creditRules} />
              <LegendaryProgress packs={data.legendary.packs} total={data.legendary.total} />
              <section className="shop__section">
                <h2 className="shop__heading-2">Le tue buste</h2>
                <p>{data.packsToOpen === 0 ? 'Non hai buste da aprire.' : `Hai ${data.packsToOpen} buste da aprire.`}</p>
                {data.packsToOpen > 0 && (
                  <LinkButton to="/collection/packs" variant="secondary" className="shop__button-2">
                    Apri le buste
                  </LinkButton>
                )}
              </section>
            </aside>
          </div>
        )}
      </div>
    </AppLayout>
  )
}

/**
 * "Il tuo credito" (your credit) box with the rules to earn credits.
 *
 * @param {object} props - the component props
 * @param {number} props.credits
 * @param {string[]} props.rules
 * @returns {JSX.Element}
 */
function CreditInfo({ credits, rules }) {
  return (
    <section className="shop__credit-info">
      <div className="shop__credit-info-row">
        <h2 className="shop__credit-info-heading">Il tuo credito</h2>
        <p className="shop__credit-info-title">{credits === undefined ? '…' : `${count.format(credits)} crediti`}</p>
      </div>
      <p className="shop__credit-info-caption">{rules}</p>
    </section>
  )
}
