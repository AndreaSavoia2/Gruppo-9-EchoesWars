import './echoes.scss'

// The 4 Echoes of the game (from the Figma "App/Scelta Eco"). They are fixed: they do not come from the backend.
// text / border / background = CSS classes with the colour of the Echo (styles in echoes.scss)
export const echoes = [
  { name: 'Dominio', description: 'Forza e comando', icon: '/icons/echoes/dominion.png', text: 'echo-text--dominion', border: 'echo-border--dominion', background: 'echo-background--dominion' },
  { name: 'Sapienza', description: 'Conoscenza e magia', icon: '/icons/echoes/wisdom.png', text: 'echo-text--wisdom', border: 'echo-border--wisdom', background: 'echo-background--wisdom' },
  { name: 'Inganno', description: 'Astuzia e trucchi', icon: '/icons/echoes/deception.png', text: 'echo-text--deception', border: 'echo-border--deception', background: 'echo-background--deception' },
  { name: 'Oblio', description: 'Ombra e oblio', icon: '/icons/echoes/oblivion.png', text: 'echo-text--oblivion', border: 'echo-border--oblivion', background: 'echo-background--oblivion' },
]

/**
 * Finds an Echo by name (e.g. "Sapienza").
 *
 * @param {string} name
 * @returns {object|undefined}
 */
export function findEcho(name) {
  return echoes.find((echo) => echo.name === name)
}
