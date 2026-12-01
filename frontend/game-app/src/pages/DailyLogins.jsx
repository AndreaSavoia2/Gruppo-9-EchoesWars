import { useEffect, useState } from 'react'
import { Link } from 'react-router'
import AppLayout from '../components/AppLayout'
import PageHeader from '../components/PageHeader'
import Skeleton from '../components/Skeleton'
import ErrorMessage from '../components/ErrorMessage'
import { getLogins } from '../api/progress'
import './DailyLogins.scss'

/**
 * 14 / D14 · /logins — calendar of the consecutive logins
 *
 * @returns {JSX.Element}
 */
export default function DailyLogins() {
  const [data, setData] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)

  /** Downloads the consecutive logins */
  async function load() {
    try {
      setData(await getLogins())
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

  const rewardOf = (day) => data?.rewards.find((r) => r.day === day)
  const nextOne = data?.rewards.find((r) => r.day > data.day)

  return (
    <AppLayout mobileBackground={null}>
      <div className="daily-logins__column">
        <PageHeader title="Accessi consecutivi" subtitle={data ? `Giorno ${data.day} di ${data.total}` : ' '}>
          <p className="daily-logins__text">
            Ogni 5 giorni consecutivi di accesso sblocchi una ricompensa. Se salti un giorno, il conteggio riparte dal giorno 1; dopo
            il giorno 30 il ciclo ricomincia.
          </p>
          <Link to="/profile" className="daily-logins__link">
            ‹ Profilo
          </Link>
        </PageHeader>
        <Link to="/profile" className="daily-logins__link-2">
          ‹ Profilo
        </Link>
        <p className="daily-logins__caption">
          Ogni 5 giorni consecutivi sblocchi una ricompensa. Se salti un giorno, riparti dal giorno 1.
        </p>

        {loading && <Skeleton className="daily-logins__skeleton" />}
        {error && <ErrorMessage />}
        {/* null = the backend does not count the logins yet */}
        {!loading && !error && !data && <p className="daily-logins__text-2">Presto disponibile.</p>}

        {data && (
          <div className="daily-logins__column-2">
            <section className="daily-logins__section">
              <h2 className="daily-logins__heading">
                Giorno {data.day} di {data.total}
              </h2>
              <ol className="daily-logins__list">
                {Array.from({ length: data.total }, (_, i) => i + 1).map((day) => (
                  <li key={day}>
                    <Day count={day} today={data.day} gift={Boolean(rewardOf(day))} />
                  </li>
                ))}
              </ol>
              <p className="daily-logins__caption-2">✓ Accesso fatto &nbsp; ▢ Oggi (bordo spesso) &nbsp; 🎁 Giorno con ricompensa</p>
            </section>

            <div className="daily-logins__column-3">
              {nextOne && (
                <section className="daily-logins__section-2">
                  <h2 className="daily-logins__heading-2">
                    <span className="daily-logins__label">Prossima: 🎁 {nextOne.name}</span>
                    <span className="daily-logins__label-2">Prossima ricompensa</span>
                  </h2>
                  <p className="daily-logins__title">🎁 {nextOne.name}</p>
                  <p className="daily-logins__caption-3">
                    Al giorno {nextOne.day} · mancano {nextOne.day - data.day} accessi
                  </p>
                </section>
              )}

              {/* 💻 Desktop: all the rewards of the cycle */}
              <section className="daily-logins__section-3">
                <h2 className="daily-logins__heading-3">Ricompense del ciclo</h2>
                <ul className="daily-logins__list-2">
                  {data.rewards.map((r) => (
                    <li
                      key={r.day}
                      className={`daily-logins__item ${r.unlocked ? 'daily-logins__item--unlocked' : 'daily-logins__item--not-unlocked'}`}
                    >
                      <span className="daily-logins__label-3">Giorno {r.day}</span>
                      <span className={`daily-logins__label-4 ${r.unlocked ? 'daily-logins__label-4--unlocked' : ''}`}>
                        {r.unlocked ? `✓ ${r.name} · sbloccata` : r.name}
                      </span>
                    </li>
                  ))}
                </ul>
              </section>
            </div>
          </div>
        )}
      </div>
    </AppLayout>
  )
}

/**
 * A calendar day (from the Figma "App/Giorno accesso"): Done · Today · Future (🎁 if there is a reward)
 *
 * @param {object} props - the component props
 * @param {number} props.count - day number
 * @param {number} props.today - today's day number
 * @param {object} [props.gift] - the reward of that day, if any
 * @returns {JSX.Element}
 */
function Day({ count, today, gift }) {
  const isDone = count < today
  const isToday = count === today
  let styleName = 'daily-logins__day--locked'
  if (isDone) styleName = 'daily-logins__day--done'
  if (isToday) styleName = 'daily-logins__day--today'

  return (
    <span
      aria-current={isToday ? 'date' : undefined}
      className={`daily-logins__day ${styleName}`}
    >
      {isDone && <span className="daily-logins__day-label" aria-hidden="true">✓</span>}
      {!isDone && !isToday && gift && <span aria-hidden="true">🎁</span>}
      {count}
      {isToday && <span className="daily-logins__day-label-2">Oggi</span>}
      {isDone && <span className="visually-hidden">, fatto</span>}
      {gift && !isDone && <span className="visually-hidden">, ricompensa</span>}
    </span>
  )
}
