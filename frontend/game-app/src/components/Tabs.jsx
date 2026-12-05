import { Link } from 'react-router'
import './Tabs.scss'

/**
 * "Pill" tabs (Carte · Mazzi · Buste, Ricevute · Inviate · Storico...).
 * tabs: [{ id, label, path }] · active: id of the selected tab
 *
 * @param {object} props - the component props
 * @param {{ id: string, label: string, path: string }[]} props.tabs
 * @param {string} props.active
 * @param {string} props.label - accessible name of the tab list
 * @param {string} [props.className='tabs--default-width']
 * @returns {JSX.Element}
 */
export default function Tabs({ tabs, active, label, className = 'tabs--default-width' }) {
  return (
    <nav aria-label={label} className={`tabs ${className}`}>
      {tabs.map((tab) => {
        const isSelected = tab.id === active
        return (
          <Link
            key={tab.id}
            to={tab.path}
            aria-current={isSelected ? 'page' : undefined}
            className={`tabs__link ${
              isSelected ? 'tabs__link--is-selected' : 'tabs__link--not-is-selected'
            }`}
          >
            {tab.label}
          </Link>
        )
      })}
    </nav>
  )
}
