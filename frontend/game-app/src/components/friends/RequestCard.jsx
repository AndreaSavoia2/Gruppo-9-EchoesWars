import InitialsAvatar from './InitialsAvatar'
import Button from '../Button'
import { howLongAgo } from '../../utils/text'
import './RequestCard.scss'

const types = {
  friendship: { text: 'Vuole diventare tuo amico', label: '👥 Amicizia', styleName: 'request-card__badge--friendship', accept: 'Accetta' },
  challenge: { text: 'Ti sfida a una partita', label: '⚔ Sfida', styleName: 'request-card__badge--challenge', accept: 'Accetta e scegli il mazzo' },
}

/**
 * A request (from the Figma "App/Richiesta"). The kind is written, not only coloured.
 * compact = true → small version for the right panel in Friends (desktop)
 *
 * @param {object} props - the component props
 * @param {object} props.request
 * @param {Function} props.onAccept
 * @param {Function} props.onDecline
 * @param {boolean} [props.compact=false]
 * @returns {JSX.Element}
 */
export default function RequestCard({ request, onAccept, onDecline, compact = false }) {
  const kind = types[request.kind]
  return (
    <article className="request-card">
      <div className="request-card__row">
        <InitialsAvatar name={request.from.name} />
        <div className="request-card__column">
          <h3 className="request-card__subheading">{request.from.name}</h3>
          <p className="request-card__caption">{kind.text}</p>
        </div>
        {!compact && (
          <span className={`request-card__label ${kind.styleName}`}>
            {kind.label}
          </span>
        )}
      </div>
      {!compact && <p className="request-card__caption-2">{howLongAgo(request.receivedOn)}</p>}
      <div className="request-card__row-2">
        <Button onClick={onAccept} className="request-card__button">
          {kind.accept}
        </Button>
        <Button variant="secondary" onClick={onDecline} className={request.kind === 'challenge' ? 'request-card__button-2--challenge' : 'request-card__button-2--not-challenge'}>
          Rifiuta
        </Button>
      </div>
    </article>
  )
}
