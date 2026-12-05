/**
 * @file Intestazione e menu, uguali in tutte le pagine protette.
 */
import { esci } from './api.js';

/** Voci del menu: [pagina, etichetta]. Per aggiungere una sezione basta una riga. */
const VOCI = [
  ['carta.html', 'Crea carta'],
  ['pacchetto.html', 'Crea pacchetto'],
  ['aggiorna-pacchetto.html', 'Aggiorna pacchetto'],
];

/**
 * Disegna intestazione e menu nei contenitori #intestazione e #menu.
 * @param {string} paginaAttiva Nome file della pagina corrente (es. "carta.html").
 */
export function creaLayout(paginaAttiva) {
  document.getElementById('intestazione').innerHTML = `
    <button class="btn-menu" type="button" aria-label="Apri il menu" aria-expanded="false">Menu</button>
    <span class="logo"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M12 1l2.6 8.4L23 12l-8.4 2.6L12 23l-2.6-8.4L1 12l8.4-2.6z" fill="#2f6fe0" stroke="#c9a255" stroke-width="1.2"/></svg>Echoes’ War <small>Backoffice</small></span>
    <button class="btn-link" type="button" id="btn-esci">Esci</button>`;
  document.getElementById('menu').innerHTML = VOCI
    .map(([url, nome]) => `<a href="${url}"${url === paginaAttiva ? ' aria-current="page"' : ''}>${nome}</a>`)
    .join('') + '<p class="firma">Nexus 9</p>';
  document.getElementById('btn-esci').addEventListener('click', esci);
  const btn = document.querySelector('.btn-menu');
  btn.addEventListener('click', () => {
    const aperto = document.body.classList.toggle('menu-aperto');
    btn.setAttribute('aria-expanded', String(aperto));
  });
}
