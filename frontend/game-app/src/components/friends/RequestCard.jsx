import InitialsAvatar from './InitialsAvatar'
import Button from '../Button'
import { useLanguage } from '../../i18n/LanguageContext'
import { howLongAgo } from '../../utils/text'
import './RequestCard.scss'

const types = {
  friendship: { text: 'requestCard.wantsFriend', label: 'requestCard.friendship', styleName: 'request-card__badge--friendship', accept: 'requestCard.accept' },
  challenge: { text: 'requestCard.challengesYou', label: 'requestCard.challenge', styleName: 'request-card__badge--challenge', accept: 'requestCard.acceptAndChoose' },
}

/**
 * A request. The kind is written, not only coloured.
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
  const { t } = useLanguage()
  const kind = types[request.kind]
  return (
    <article className="request-card">
      <div className="request-card__row">
        <InitialsAvatar name={request.from.name} />
        <div className="request-card__column">
          <h3 className="request-card__subheading">{request.from.name}</h3>
          <p className="request-card__caption">{t(kind.text)}</p>
        </div>
        {!compact && (
          <span className={`request-card__label ${kind.styleName}`}>
            {t(kind.label)}
          </span>
        )}
      </div>
      {!compact && <p className="request-card__caption-2">{howLongAgo(request.receivedOn)}</p>}
      <div className="request-card__row-2">
        <Button onClick={onAccept} className="request-card__button">
          {t(kind.accept)}
        </Button>
        <Button variant="secondary" onClick={onDecline} className={request.kind === 'challenge' ? 'request-card__button-2--challenge' : 'request-card__button-2--not-challenge'}>{t('requestCard.decline')}</Button>
      </div>
    </article>
  )
}
