import TradeCard from './TradeCard'
import './CardPair.scss'

/**
 * The two cards of a trade, with the symbol in the middle (⇄ or ✓ once the trade is done)
 *
 * @param {object} props - the component props
 * @param {object} props.left
 * @param {object} props.right
 * @param {string} [props.symbol='⇄']
 * @param {object} [props.options] - all the other props
 * @returns {JSX.Element}
 */
export default function CardPair({ left, right, symbol = '⇄', ...options }) {
  return (
    <div className="card-pair">
      <TradeCard {...left} {...options} />
      <span aria-hidden="true" className={`card-pair__title ${symbol === '✓' ? 'card-pair__title--symbol' : 'card-pair__title--not-symbol'}`}>
        {symbol}
      </span>
      <TradeCard {...right} {...options} />
    </div>
  )
}
