/**
 * @file Pagine "Crea pacchetto" e "Aggiorna pacchetto" (stessa logica, modo scelto da data-modo sul form).
 */
import { richiediAccesso, getLista, creaPacchetto, aggiornaPacchetto, messaggioErrore } from '../api.js';
import { creaLayout } from '../layout.js';
import { CODICE_CREATO } from '../config.js';
import { validaPacchetto } from '../validators.js';
import {
  leggiForm, mostraErrori, attivaValidazioneLive, mostraAvviso, nascondiAvviso, popolaSelect, impostaCaricamento,
} from '../form-utils.js';

richiediAccesso();
const form = document.querySelector('form[data-modo]');
const aggiorna = form.dataset.modo === 'aggiorna';
creaLayout(aggiorna ? 'aggiorna-pacchetto.html' : 'pacchetto.html');

/**
 * @param {object} valori Valori del form.
 * @returns {Object<string,string>} Errori di validazione.
 */
const valida = (valori) => validaPacchetto(valori, { aggiorna });
const live = attivaValidazioneLive(form, valida);

/** Carica i pacchetti esistenti nella select di aggiornamento. */
async function caricaPacchetti() {
  try {
    popolaSelect(form.elements.pacchettoId, await getLista('pacchetti'));
  } catch (e) {
    mostraAvviso('errore', `Pacchetti non caricati. ${messaggioErrore(e)}`);
  }
}

/** Mostra le probabilità effettive che derivano dalle due soglie (la leggendaria la ricava il server). */
function aggiornaRiepilogo() {
  const riepilogo = document.getElementById('riepilogo');
  if (!riepilogo) return;
  const { percentualeComune: c, percentualeRara: r } = leggiForm(form);
  const valide = Number.isInteger(c) && Number.isInteger(r) && c >= 0 && c <= r && r <= 100;
  riepilogo.textContent = valide
    ? `Per ogni carta casuale: comune ${c}% · rara ${r - c}% · leggendaria ${100 - r}%.`
    : '';
}

form.addEventListener('input', aggiornaRiepilogo);
form.addEventListener('reset', () => setTimeout(aggiornaRiepilogo));

if (aggiorna) {
  caricaPacchetti();
}

form.addEventListener('submit', async (ev) => {
  ev.preventDefault();
  nascondiAvviso();
  const valori = leggiForm(form);
  const errori = valida(valori);
  live.toccaTutti();
  mostraErrori(form, errori);
  if (Object.keys(errori).length) return;
  const bottone = form.querySelector('button[type="submit"]');
  impostaCaricamento(bottone, true);
  try {
    let creato;
    if (aggiorna) await aggiornaPacchetto(valori.pacchettoId, valori);
    else creato = await creaPacchetto(valori);
    const codice = CODICE_CREATO(creato);
    mostraAvviso('successo', aggiorna ? 'Pacchetto aggiornato correttamente.'
      : `Pacchetto creato correttamente${codice ? ` (codice: ${codice})` : ''}.`);
    if (!aggiorna) { form.reset(); live.azzera(); mostraErrori(form, {}); }
  } catch (e) {
    if (e.campi) mostraErrori(form, e.campi); // errori del server sotto il campo giusto
    mostraAvviso('errore', messaggioErrore(e));
  } finally {
    impostaCaricamento(bottone, false);
  }
});
