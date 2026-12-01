import { useState } from 'react'
import { Link, useNavigate } from 'react-router'
import AppLayout from '../components/AppLayout'
import PageHeader from '../components/PageHeader'
import Button from '../components/Button'
import { echoes } from '../data/echoes'
import { DECK_RULES } from '../data/rules'
import './NewDeck.scss'

/**
 * 5q · 5r · /collection/decks/new — Step 1: choose the 2 Echoes
 *
 * @returns {JSX.Element}
 */
export default function NewDeck() {
  const navigate = useNavigate()
  const [chosen, setChosen] = useState([])
  const full = chosen.length === DECK_RULES.echoes
  const missing = DECK_RULES.echoes - chosen.length

  /** Selects or deselects an Echo (at most 2). */
  function toggleEcho(name) {
    if (chosen.includes(name)) setChosen(chosen.filter((n) => n !== name))
    else if (!full) setChosen([...chosen, name])
  }

  /** Goes to step 2 with the chosen Echoes in the address. */
  function next() {
    // The chosen Echoes travel in the address: /collection/decks/new/cards?echo=Sapienza&echo=Oblio
    const params = new URLSearchParams(chosen.map((echo) => ['echo', echo]))
    navigate(`/collection/decks/new/cards?${params}`)
  }

  return (
    <AppLayout activePage="collection" mobileBackground="/images/deck-background.png" desktopBackground="/images/deck-background-desktop.png">
      <div className="new-deck__column">
        <PageHeader title="Nuovo mazzo" subtitle="Passo 1 di 2 · Scegli 2 Echi" />
        <Link to="/collection/decks" className="new-deck__link">
          ‹ Mazzi
        </Link>
        <p>Un mazzo usa solo carte di 2 Echi. Tocca due riquadri: potrai cambiarli finché non salvi.</p>

        <ul className="new-deck__list">
          {echoes.map((echo) => {
            const chosenOne = chosen.includes(echo.name)
            const disabledLook = full && !chosenOne
            return (
              <li key={echo.name}>
                <button
                  type="button"
                  onClick={() => toggleEcho(echo.name)}
                  disabled={disabledLook}
                  aria-pressed={chosenOne}
                  className={`new-deck__button ${
                    chosenOne ? 'new-deck__button--chosen-one' : 'new-deck__button--not-chosen-one'
                  } ${disabledLook ? 'new-deck__button--disabled-look' : ''}`}
                >
                  <span className={`new-deck__label ${echo.background}`} />
                  <img src={echo.icon} alt="" className="new-deck__icon" />
                  <span className="new-deck__label-2">{echo.name}</span>
                  <span className="new-deck__label-3">
                    {chosenOne ? '✓ Scelto' : disabledLook ? `Hai già ${DECK_RULES.echoes} Echi` : echo.description}
                  </span>
                </button>
              </li>
            )
          })}
        </ul>

        <p className="new-deck__text" aria-live="polite">
          {chosen.length} di {DECK_RULES.echoes} Echi scelti{chosen.length > 0 && `: ${chosen.join(' + ')}`}
        </p>
        <Button onClick={next} disabled={!full} className="new-deck__button-2">
          {full ? 'Continua' : `Scegli ancora ${missing} ${missing === 1 ? 'Eco' : 'Echi'}`}
        </Button>
      </div>
    </AppLayout>
  )
}
