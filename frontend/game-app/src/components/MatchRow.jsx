import { Link } from 'react-router'
import './MatchRow.scss'

// A history row: outcome (icon + word) + opponent (or deck) + a detail line (date or round).
// path (optional): the row becomes a link (e.g. to the match details)
const styles = {
  victory: {
    box: 'match-row__outcome--victory',
    icon: '/icons/victory.svg',
    text: 'Vittoria',
  },
  defeat: {
    box: 'match-row__outcome--defeat',
    icon: '/icons/defeat.svg',
    text: 'Sconfitta',
  },
  draw: {
    box: 'match-row__outcome--draw',
    icon: '/icons/draw.svg',
    text: 'Pareggio',
  },
}

/**
 * Row of a match in the lists (Home, History): outcome, opponent and a small detail line.
 *
 * @param {object} props - the component props
 * @param {'victory'|'defeat'|'draw'} props.outcome
 * @param {string} props.opponent
 * @param {number} [props.round] - shown as "14 round" if there is no detail
 * @param {string} [props.detail] - e.g. the date of the match
 * @param {string} [props.path]
 * @param {boolean} [props.withVs=false]
 * @returns {JSX.Element}
 */
export default function MatchRow({ outcome, opponent, round, detail, path, withVs = false }) {
  const styleName = styles[outcome]

  const Wrapper = path ? Link : 'div'
  return (
    <Wrapper to={path} className="match-row">
      <div
        className={`match-row__column ${styleName.box}`}
      >
        <img src={styleName.icon} alt="" className="match-row__icon" />
        <span className="match-row__label">{styleName.text}</span>
      </div>
      <div className="match-row__column-2">
        <p className="match-row__text">{withVs ? `vs ${opponent}` : opponent}</p>
        {(detail || round) && <p className="match-row__caption">{detail || `${round} round`}</p>}
      </div>
    </Wrapper>
  )
}
