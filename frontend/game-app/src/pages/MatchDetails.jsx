import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router'
import AppLayout from '../components/AppLayout'
import PageHeader from '../components/PageHeader'
import { LinkButton } from '../components/Button'
import Skeleton from '../components/Skeleton'
import ErrorMessage from '../components/ErrorMessage'
import { getMatch } from '../api/matches'
import { readableDate, initials } from '../utils/text'
import './MatchDetails.scss'

const outcomes = {
  victory: { text: 'Vittoria', icon: '/icons/victory.svg', emoji: '🏆', styleName: 'match-details__outcome--victory' },
  draw: { text: 'Pareggio', icon: '/icons/draw.svg', emoji: '🤝', styleName: 'match-details__outcome--draw' },
  defeat: { text: 'Sconfitta', icon: '/icons/defeat.svg', emoji: '✕', styleName: 'match-details__outcome--defeat' },
}

/**
 * G6 / DG5 · /match/:id/details
 *
 * @returns {JSX.Element}
 */
export default function MatchDetails() {
  const { id } = useParams()
  const [match, setMatch] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)

  /** Downloads the match */
  async function load() {
    try {
      setMatch(await getMatch(id))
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

  return (
    <AppLayout activePage="play" mobileBackground="/images/play-background.png">
      <div className="match-details__column">
        <PageHeader title="Dettaglio partita" subtitle={match ? readableDate(match.playedOn) : ''}>
          <Link to={`/match/${id}`} className="match-details__link">
            ‹ Risultato
          </Link>
        </PageHeader>

        {/* 📱 Mobile: "‹ Risultato" under the title, dark gold colour */}
        <Link to={`/match/${id}`} className="match-details__link-2">
          ‹ Risultato
        </Link>

        {loading && <Skeleton className="match-details__skeleton" />}
        {error && <ErrorMessage text="Impossibile caricare la partita. Riprova più tardi." />}
        {match && <Content match={match} />}
      </div>
    </AppLayout>
  )
}

/**
 * Content of the match details: outcome, players, stats and buttons.
 *
 * @param {object} props - the component props
 * @param {object} props.match
 * @returns {JSX.Element}
 */
function Content({ match }) {
  const outcome = outcomes[match.outcome]
  const { opponent } = match

  // Table rows: label + value
  const stats = [
    ['Round giocati', `${match.round} / ${match.roundMax}`],
    ['PV finali', `${match.myHp} – ${match.opponentHp}`],
    ['Carte rimaste', `${match.myCardsLeft} – ${match.opponentCardsLeft}`],
    ['Come è finita', match.endReason],
    ['Crediti guadagnati', `+${match.creditsEarned}`],
  ]

  return (
    <>
      <div className="match-details__content">
        {/* Outcome + the two players */}
        <section className="match-details__content-section">
          <p className={`match-details__content-text ${outcome.styleName}`}>
            <img src={outcome.icon} alt="" className="match-details__content-icon" />
            <span aria-hidden="true" className="match-details__content-label">{outcome.emoji}</span>
            {outcome.text}
          </p>
          <div className="match-details__content-row">
            <Player initials="TU" name="Tu" deck={match.myDeck} />
            <span className="match-details__content-title">VS</span>
            <Player initials={initials(opponent.name)} name={opponent.name} deck={opponent.deck} />
          </div>
        </section>

        {/* Stats: <dl> = list of "name → value" */}
        <section className="match-details__content-section-2">
          <p className="match-details__content-caption">Valori: Tu – {opponent.name}</p>
          <dl>
            {stats.map(([label, value]) => (
              <div
                key={label}
                className="match-details__content-row-2"
              >
                <dt>{label}</dt>
                <dd className="match-details__content-value">{value}</dd>
              </div>
            ))}
          </dl>
        </section>
      </div>

      <div className="match-details__content-column">
        <LinkButton to={`/match/${match.id}/replay`} className="match-details__content-button">
          ▶ Rivedi partita
        </LinkButton>
        <LinkButton to="/" variant="secondary" className="match-details__content-button-2">
          Torna alla home
        </LinkButton>
      </div>
    </>
  )
}

/**
 * A player in the "VS" box: initials, name and deck used.
 *
 * @param {object} props - the component props
 * @param {string} props.initials
 * @param {string} props.name
 * @param {string} props.deck
 * @returns {JSX.Element}
 */
function Player({ initials, name, deck }) {
  return (
    <div className="match-details__player">
      <span className="match-details__player-title">
        {initials}
      </span>
      <span className="match-details__player-label">{name}</span>
      <span className="match-details__player-label-2">{deck}</span>
    </div>
  )
}
