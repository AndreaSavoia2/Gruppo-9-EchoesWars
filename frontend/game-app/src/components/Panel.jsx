import './Panel.scss'

/**
 * Container with a title (e.g. "Ultime partite", "Prove degli Echi").
 *
 * @param {object} props - the component props
 * @param {string} props.title
 * @param {React.ReactNode} props.children
 * @returns {JSX.Element}
 */
export default function Panel({ title, children }) {
  return (
    <section className="panel">
      <h2 className="panel__heading">{title}</h2>
      {children}
    </section>
  )
}
