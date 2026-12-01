import { Link } from 'react-router'
import './Button.scss'

// App button styles (from the Figma "App/Bottone"), at least 44px high.
//   primary     → solid gold: the main action (only one per screen)
//   secondary   → border only: alternative / cancel
//   destructive → red border and text: an action that cannot be undone (always with confirmation!)
const variants = {
  primary: 'button--primary',
  secondary: 'button--secondary',
  destructive: 'button--destructive',
}
const base =
  'button'

/**
 * <Button> = a real <button> (for actions: send, confirm...)
 *
 * @param {object} props - the component props
 * @param {string} [props.variant='primary']
 * @param {string} [props.className='button--full-width']
 * @param {React.ReactNode} props.children
 * @param {object} [props.otherProps] - all the other props
 * @returns {JSX.Element}
 */
export default function Button({ variant = 'primary', className = 'button--full-width', children, ...otherProps }) {
  return (
    <button className={`${base} ${variants[variant]} ${className}`} {...otherProps}>
      {children}
    </button>
  )
}

/**
 * <LinkButton> = looks like a button but goes to another page
 *
 * @param {object} props - the component props
 * @param {string} [props.variant='primary']
 * @param {string} [props.className='button--full-width']
 * @param {React.ReactNode} props.children
 * @param {object} [props.otherProps] - all the other props
 * @returns {JSX.Element}
 */
export function LinkButton({ variant = 'primary', className = 'button--full-width', children, ...otherProps }) {
  return (
    <Link className={`${base} ${variants[variant]} ${className}`} {...otherProps}>
      {children}
    </Link>
  )
}
