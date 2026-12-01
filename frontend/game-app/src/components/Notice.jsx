import './Notice.scss'

// Coloured notice box (from the Figma). kind: info · error · success
const styles = {
  info: { box: 'notice--info', icon: 'i', color: 'notice__icon--info' },
  error: { box: 'notice--error', icon: '⚠', color: 'notice__icon--error' },
  success: { box: 'notice--success', icon: '✓', color: 'notice__icon--success' },
}

/**
 * withBar = true → thick border only on the left (as in Trades)
 *
 * @param {object} props - the component props
 * @param {'info'|'error'|'success'} [props.kind='info']
 * @param {string} [props.icon]
 * @param {boolean} [props.withBar=false]
 * @param {React.ReactNode} props.children
 * @returns {JSX.Element}
 */
export default function Notice({ kind = 'info', icon, withBar = false, children }) {
  const styleName = styles[kind]
  return (
    <p
      role={kind === 'error' ? 'alert' : undefined}
      className={`notice ${styleName.box} ${
        withBar ? 'notice--with-bar' : 'notice--not-with-bar'
      }`}
    >
      <span aria-hidden="true" className={`notice__label ${styleName.color}`}>
        {icon ?? styleName.icon}
      </span>
      <span className="notice__label-2">{children}</span>
    </p>
  )
}
