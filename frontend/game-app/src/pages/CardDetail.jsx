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
import { useLanguage } from '../i18n/LanguageContext'
import CardImage from '../components/card/CardImage'
import './CardDetail.scss'

// Label colour for every Echo
const echoColor = {
  Dominio: 'card-detail__tag--dominion',
  Sapienza: 'card-detail__tag--wisdom',
  Inganno: 'card-detail__tag--deception',
  Oblio: 'card-detail__tag--oblivion',
}

/**
 * /collection/card/:id
 *
 * @returns {JSX.Element}
 */
export default function CardDetail() {
  const { t, label } = useLanguage()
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
      setConversion({ inProgress: false, outcome: null, error: t('cardDetail.conversionFailed') })
    }
  }

  return (
    <AppLayout activePage="collection" mobileBackground="/images/collection-background.png" desktopBackground="/images/collection-background.png">
      <div className="card-detail__column">
        <Link to="/collection" className="card-detail__link">{t('cardDetail.collection')}</Link>

        {loading && <Skeleton className="card-detail__skeleton" />}
        {error && <ErrorMessage text={t('cardDetail.cannotLoadTheCard')} />}

        {card && (
          <div className="card-detail__column-2">
            {/* Big card with the copies: it is a button, tapping it opens the enlarged version (6e) */}
            <div className="card-detail__column-3">
              <button
                type="button"
                onClick={() => setEnlarged(true)}
                aria-label={t('cardDetail.enlargeTheCard', { name: card.name })}
                className="card-detail__button"
              >
                <CardImage card={card} className="card-detail__card-image" />
                <span className="card-detail__label">
                  ×{card.amount}
                  <span className="visually-hidden">{t('cardDetail.copies')}</span>
                </span>
              </button>
              {/* aria-hidden: for the screen reader the button label is enough */}
              <p aria-hidden="true" className="card-detail__caption">
                🔍 <span className="card-detail__label-2">{t('cardDetail.tap')}</span>
                <span className="card-detail__label-3">{t('cardDetail.click')}</span>{t('cardDetail.theCardToSee')}</p>
            </div>

            <div className="card-detail__column-4">
              <h1 className="card-detail__title">{card.name}</h1>

              {/* Labels: coloured on mobile, neutral with "Eco:" and "Scuola:" on desktop */}
              <ul className="card-detail__list">
                <Tag mobile={label(card.echo)} desktop={t('cardDetail.echo', { echo: label(card.echo) })} color={echoColor[card.echo]} />
                <Tag mobile={label(card.school)} desktop={t('cardDetail.school', { school: label(card.school) })} color="card-detail__tag--plain" />
                <Tag mobile={label(card.rarity)} desktop={`◆ ${label(card.rarity)}`} color={rarityBorder[card.rarity]} />
              </ul>

              <Stats card={card} />

              {/* Desktop: abilities and copies */}
              <section className="card-detail__section">
                <h2 className="card-detail__heading">{t('cardDetail.ability', { value: card.effect?.name ?? (card.ability ? label(card.ability) : t('cardDetail.none')) })}</h2>
                <p>{t('cardDetail.youOwnCopiesAre', { amount: card.amount, copiesInDecks: card.copiesInDecks })}</p>
              </section>

              {/* Conversion succeeded */}
              {conversion.outcome && (
                <p role="status" className="card-detail__caption-2">
                  <span aria-hidden="true" className="card-detail__label-4">✓</span>{t('cardDetail.creditsAddedYouHave', { creditsAdded: conversion.outcome.creditsAdded, amount: conversion.outcome.amount })}</p>
              )}

              <div className="card-detail__column-5">
                <LinkButton to="/collection/decks" className="card-detail__button-2">{t('cardDetail.addToADeck')}</LinkButton>
                <LinkButton to="/trades" variant="secondary" className="card-detail__button-3">{t('cardDetail.proposeATrade')}</LinkButton>
                {/* Mobile: red button to convert */}
                {card.conversion && (
                  <Button variant="destructive" onClick={() => setConfirmOpen(true)} className="card-detail__button-4">{t('cardDetail.convertCopiesIntoCredits', { copies: card.conversion.copies })}</Button>
                )}
              </div>

              {/* Desktop: "Converti i doppioni" (convert duplicates) box */}
              {card.conversion && (
                <section className="card-detail__section-2">
                  <h2 className="card-detail__heading-2">{t('cardDetail.convertTheDuplicatesInto')}</h2>
                  <p>{t('cardDetail.youCanConvertIdentical', { copies: card.conversion.copies })}{' '}
                    {t('cardDetail.youGetCredits', { rarity: label(card.rarity), credits: card.conversion.credits })}</p>
                  <Notice />
                  <Button variant="destructive" onClick={() => setConfirmOpen(true)} className="card-detail__button-5">{t('cardDetail.convertCopiesIntoCredits2', { copies: card.conversion.copies, credits: card.conversion.credits })}</Button>
                </section>
              )}
            </div>
          </div>
        )}
      </div>

      {/* Confirmation before deleting the copies */}
      {enlarged && card && <EnlargedCard card={card} onClose={closeEnlarged} />}
      {confirmOpen && card?.conversion && (
        <Modal title={t('cardDetail.convertCopies', { copies: card.conversion.copies })} onClose={closeConfirm}>
          <p className="card-detail__text">{t('cardDetail.youWillGetCredits', { credits: card.conversion.credits, rarity: label(card.rarity), copies: card.conversion.copies, name: card.name, value: card.amount - card.conversion.copies })}</p>
          <Button variant="destructive" onClick={convert} disabled={conversion.inProgress}>
            {conversion.inProgress ? t('cardDetail.converting') : t('cardDetail.convertAndGetCredits', { credits: card.conversion.credits })}
          </Button>
          <Button variant="secondary" onClick={closeConfirm}>{t('cardDetail.cancel')}</Button>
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
  const { t } = useLanguage()
  const values = [
    ['ATK', card.atk],
    ['DEF', card.def],
    [t('filters.cost'), card.cost],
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
        <dt className="card-detail__stats-term-2">{t('cardDetail.effect')}</dt>
        <dd className="card-detail__stats-value-2">{card.effect?.name ?? card.ability ?? t('cardDetail.none')}</dd>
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
  const { t } = useLanguage()
  return (
    <p className="card-detail__notice">
      <span aria-hidden="true" className="card-detail__notice-label">⚠</span>{t('cardDetail.theConvertedCopiesAre')}</p>
  )
}
