import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router'
import AppLayout from '../components/AppLayout'
import Button, { LinkButton } from '../components/Button'
import Modal from '../components/Modal'
import EnlargedCard from '../components/collection/EnlargedCard'
import Skeleton from '../components/Skeleton'
import ErrorMessage from '../components/ErrorMessage'
import { useUser } from '../context/UserContext'
import { convertCopies, getCard } from '../api/collection'
import { rarityBorder } from '../data/rarity'
import { normalizeCard } from '../data/cards'
import CardImage from '../components/card/CardImage'
import './CardDetail.scss'

// Label colour for every Echo ("factions" colours of the Figma)
const echoColor = {
  Dominio: 'card-detail__tag--dominion',
  Sapienza: 'card-detail__tag--wisdom',
  Inganno: 'card-detail__tag--deception',
  Oblio: 'card-detail__tag--oblivion',
}

/**
 * 6 · 6c · 6d · 6e / D6 · D6b · D6c · /collection/card/:id
 *
 * @returns {JSX.Element}
 */
export default function CardDetail() {
  const { id } = useParams()
  const [data, setData] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)

  /** Downloads the card. It is called again after converting the duplicates. */
  async function load() {
    try {
      setData(await getCard(id))
      setError(null)
    } catch (err) {
      setError(err)
    } finally {
      setLoading(false)
    }
  }

  // [id] = again every time id changes
  useEffect(() => {
    load()
  }, [id])
  // Translates the backend codes into Italian (e.g. "DOMINION" → "Dominio", "COMMON" → "Comune")
  const card = data && normalizeCard(data)
  const { reload: reloadUser } = useUser()

  const [confirmOpen, setConfirmOpen] = useState(false)
  const [conversion, setConversion] = useState({ inProgress: false, outcome: null, error: null })
  const closeConfirm = () => setConfirmOpen(false)
  // 6e: enlarged card open yes/no
  const [enlarged, setEnlarged] = useState(false)
  const closeEnlarged = () => setEnlarged(false)

  /** Converts the duplicates of this card into credits. */
  async function convert() {
    setConversion({ inProgress: true, outcome: null, error: null })
    try {
      const outcome = await convertCopies(id)
      setConversion({ inProgress: false, outcome, error: null })
      setConfirmOpen(false)
      load() // refreshes the card copies
      reloadUser() // refreshes the credits at the top
    } catch {
      setConversion({ inProgress: false, outcome: null, error: 'Conversione non riuscita. Riprova.' })
    }
  }

  return (
    <AppLayout activePage="collection" mobileBackground="/images/collection-background.png" desktopBackground="/images/collection-background.png">
      <div className="card-detail__column">
        <Link to="/collection" className="card-detail__link">
          ‹ Collezione
        </Link>

        {loading && <Skeleton className="card-detail__skeleton" />}
        {error && <ErrorMessage text="Impossibile caricare la carta. Riprova più tardi." />}

        {card && (
          <div className="card-detail__column-2">
            {/* Big card with the copies: it is a button, tapping it opens the enlarged version (6e) */}
            <div className="card-detail__column-3">
              <button
                type="button"
                onClick={() => setEnlarged(true)}
                aria-label={`Ingrandisci la carta ${card.name}`}
                className="card-detail__button"
              >
                <CardImage card={card} className="card-detail__card-image" />
                <span className="card-detail__label">
                  ×{card.amount}
                  <span className="visually-hidden"> copie</span>
                </span>
              </button>
              {/* aria-hidden: for the screen reader the button label is enough */}
              <p aria-hidden="true" className="card-detail__caption">
                🔍 <span className="card-detail__label-2">Tocca</span>
                <span className="card-detail__label-3">Clicca</span> la carta per vederla in grande
              </p>
            </div>

            <div className="card-detail__column-4">
              <h1 className="card-detail__title">{card.name}</h1>

              {/* Labels: coloured on mobile, neutral with "Eco:" and "Scuola:" on desktop */}
              <ul className="card-detail__list">
                <Tag mobile={card.echo} desktop={`Eco: ${card.echo}`} color={echoColor[card.echo]} />
                <Tag mobile={card.school} desktop={`Scuola: ${card.school}`} color="card-detail__tag--plain" />
                <Tag mobile={card.rarity} desktop={`◆ ${card.rarity}`} color={rarityBorder[card.rarity]} />
              </ul>

              <Stats card={card} />

              {/* 💻 Desktop: abilities and copies */}
              <section className="card-detail__section">
                <h2 className="card-detail__heading">Abilità: {card.effect?.name ?? card.ability ?? "Nessuna"}</h2>
                <p>
                  Ne possiedi {card.amount} copie · {card.copiesInDecks} sono nei tuoi mazzi attivi.
                </p>
              </section>

              {/* 6d · Conversion succeeded */}
              {conversion.outcome && (
                <p role="status" className="card-detail__caption-2">
                  <span aria-hidden="true" className="card-detail__label-4">✓</span>
                  +{conversion.outcome.creditsAdded} crediti aggiunti. Ti restano {conversion.outcome.amount} copie di
                  questa carta.
                </p>
              )}

              <div className="card-detail__column-5">
                <LinkButton to="/collection/decks" className="card-detail__button-2">
                  Aggiungi a un mazzo
                </LinkButton>
                <LinkButton to="/trades" variant="secondary" className="card-detail__button-3">
                  Proponi uno scambio
                </LinkButton>
                {/* 📱 Mobile: red button to convert */}
                {card.conversion && (
                  <Button variant="destructive" onClick={() => setConfirmOpen(true)} className="card-detail__button-4">
                    Converti {card.conversion.copies} copie in crediti
                  </Button>
                )}
              </div>

              {/* 💻 Desktop: "Converti i doppioni" (convert duplicates) box */}
              {card.conversion && (
                <section className="card-detail__section-2">
                  <h2 className="card-detail__heading-2">Converti i doppioni in crediti</h2>
                  <p>
                    Puoi convertire {card.conversion.copies} copie identiche di questa carta. Per una carta{' '}
                    {card.rarity} ricevi {card.conversion.credits} crediti.
                  </p>
                  <Notice />
                  <Button variant="destructive" onClick={() => setConfirmOpen(true)} className="card-detail__button-5">
                    Converti {card.conversion.copies} copie in {card.conversion.credits} crediti
                  </Button>
                </section>
              )}
            </div>
          </div>
        )}
      </div>

      {/* 6c / D6b · Confirmation before deleting the copies */}
      {enlarged && card && <EnlargedCard card={card} onClose={closeEnlarged} />}
      {confirmOpen && card?.conversion && (
        <Modal title={`Convertire ${card.conversion.copies} copie?`} onClose={closeConfirm}>
          <p className="card-detail__text">
            Riceverai {card.conversion.credits} crediti (carta {card.rarity}). Le {card.conversion.copies} copie di
            “{card.name}” verranno eliminate per sempre. Ti resteranno {card.amount - card.conversion.copies} copie.
          </p>
          <Button variant="destructive" onClick={convert} disabled={conversion.inProgress}>
            {conversion.inProgress ? 'Conversione…' : `Converti e ricevi ${card.conversion.credits} crediti`}
          </Button>
          <Button variant="secondary" onClick={closeConfirm}>
            Annulla
          </Button>
          {conversion.error && <ErrorMessage text={conversion.error} />}
        </Modal>
      )}
    </AppLayout>
  )
}

/**
 * Card tag (Echo, School, Rarity): different text on mobile and desktop.
 *
 * @param {object} props - the component props
 * @param {string} props.mobile - text on mobile
 * @param {string} props.desktop - text on desktop
 * @param {string} props.color - CSS class with the colours (e.g. "card-detail__tag--dominion")
 * @returns {JSX.Element}
 */
function Tag({ mobile, desktop, color }) {
  return (
    <li>
      <span className={`card-detail__tag-label ${color}`}>
        {mobile}
      </span>
      <span className="card-detail__tag-label-2">
        {desktop}
      </span>
    </li>
  )
}

/**
 * ATK · DEF · Cost (+ Effect only on mobile)
 *
 * @param {object} props - the component props
 * @param {object} props.card
 * @returns {JSX.Element}
 */
function Stats({ card }) {
  const values = [
    ['ATK', card.atk],
    ['DEF', card.def],
    ['Costo', card.cost],
  ]
  return (
    <dl className="card-detail__stats">
      {values.map(([name, value]) => (
        <div
          key={name}
          className="card-detail__stats-row"
        >
          <dt className="card-detail__stats-term">{name}</dt>
          <dd className="card-detail__stats-value">{value}</dd>
        </div>
      ))}
      <div className="card-detail__stats-row-2">
        <dt className="card-detail__stats-term-2">Effetto</dt>
        <dd className="card-detail__stats-value-2">{card.effect?.name ?? card.ability ?? "Nessuna"}</dd>
      </div>
    </dl>
  )
}

/**
 * Red warning: the converted copies are deleted for ever.
 *
 * @returns {JSX.Element}
 */
function Notice() {
  return (
    <p className="card-detail__notice">
      <span aria-hidden="true" className="card-detail__notice-label">⚠</span>
      Le copie convertite vengono eliminate per sempre. Le carte usate nei mazzi attivi non vengono convertite.
    </p>
  )
}
