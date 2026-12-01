import './SelectableRow.scss'

/**
 * Row to choose (from the Figma "App/Opzione"): icon, title, detail, arrow.
 * Selected = gold background + thick border + check mark (not just the colour).
 *
 * @param {object} props - the component props
 * @param {string} props.title
 * @param {string} props.detail
 * @param {boolean} props.selected
 * @param {Function} props.onChoose
 * @param {string} [props.icon='/icons/person.svg']
 * @param {string} [props.desktopIcon=icon]
 * @returns {JSX.Element}
 */
export default function SelectableRow({ title, detail, selected, onChoose, icon = '/icons/person.svg', desktopIcon = icon }) {
  return (
    <button
      type="button"
      onClick={onChoose}
      aria-pressed={selected}
      className={`selectable-row ${
        selected ? 'selectable-row--selected' : 'selectable-row--not-selected'
      }`}
    >
      <span className="selectable-row__label">
        <img src={icon} alt="" className="selectable-row__icon" />
        <img src={desktopIcon} alt="" className="selectable-row__icon-2" />
      </span>
      <span className="selectable-row__label-2">
        <span className="selectable-row__label-3">{title}</span>
        <span className="selectable-row__label-4">{detail}</span>
      </span>
      <img src={selected ? '/icons/check.svg' : '/icons/arrow-right.svg'} alt="" className="selectable-row__icon-3" />
    </button>
  )
}
