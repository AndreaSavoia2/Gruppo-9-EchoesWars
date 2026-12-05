import { useState } from 'react'
import { Link, useNavigate } from 'react-router'
import AppLayout from '../components/AppLayout'
import PageHeader from '../components/PageHeader'
import Button from '../components/Button'
import { echoes } from '../data/echoes'
import { useLanguage } from '../i18n/LanguageContext'
import { DECK_RULES } from '../data/rules'
import './NewDeck.scss'

/**
 * /collection/decks/new — Step 1: choose the 2 Echoes
 *
 * @returns {JSX.Element}
 */
export default function NewDeck() {
  const { t, label } = useLanguage()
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
        <PageHeader title={t('newDeck.newDeck')} subtitle={t('newDeck.step1Of2')} />
        <Link to="/collection/decks" className="new-deck__link">{t('newDeck.decks')}</Link>
        <p>{t('newDeck.aDeckOnlyUses')}</p>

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
                  <span className="new-deck__label-2">{label(echo.name)}</span>
                  <span className="new-deck__label-3">
                    {chosenOne ? t('newDeck.chosen') : disabledLook ? t('newDeck.youAlreadyHaveEchoes', { echoes: DECK_RULES.echoes }) : t(`echoDescription.${echo.name}`)}
                  </span>
                </button>
              </li>
            )
          })}
        </ul>

        <p className="new-deck__text" aria-live="polite">
          {t('newDeck.echoesChosen', { count: chosen.length, echoes: DECK_RULES.echoes })}
          {chosen.length > 0 && `: ${chosen.map(label).join(' + ')}`}
        </p>
        <Button onClick={next} disabled={!full} className="new-deck__button-2">
          {full ? t('newDeck.continue') : missing === 1 ? t('newDeck.chooseOneMore') : t('newDeck.chooseMore', { missing })}
        </Button>
      </div>
    </AppLayout>
  )
}
