import AppLayout from './AppLayout'
import './ErrorScreen.scss'

// Colours of the circle with the icon, one per kind of problem (from the Figma E1-E3)
const iconColors = {
  info: 'error-screen__icon--info', //       E1 · You are offline (purple)
  error: 'error-screen__icon--error', //  E2 · Server not reachable (red)
  notice: 'error-screen__icon--notice', //            E3 · Match interrupted (gold)
}

/**
 * Full screen for the "big" errors: title, explanation, icon and buttons at the bottom.
 * The buttons are passed by whoever uses it (children), because they change from error to error.
 *
 * Example:
 *   <ErrorScreen title="Sei offline" text="Controlla..." icon="📶" color="info">
 *     <Button onClick={retry}>Riprova</Button>
 *   </ErrorScreen>
 *
 * @param {object} props - the component props
 * @param {string} props.title
 * @param {string} props.text
 * @param {string} props.icon
 * @param {'info'|'error'|'notice'} [props.color='error']
 * @param {React.ReactNode} props.children
 * @returns {JSX.Element}
 */
export default function ErrorScreen({ title, text, icon, color = 'error', children }) {
  return (
    <AppLayout mobileBackground="/images/play-background.png" hideMobileMenu>
      {/* role="alert": the screen reader reads the message straight away */}
      <div role="alert" className="error-screen__column">
        <div className="error-screen__column-2">
          <h1 className="error-screen__title">{title}</h1>
          <p>{text}</p>
        </div>

        {/* aria-hidden: the emoji is only decorative, the title already says everything */}
        <div
          aria-hidden="true"
          className={`error-screen__row ${iconColors[color]}`}
        >
          {icon}
        </div>

        {/* mt-auto: on mobile it pushes the buttons to the bottom of the screen */}
        <div className="error-screen__column-3">
          {children}
        </div>
      </div>
    </AppLayout>
  )
}
