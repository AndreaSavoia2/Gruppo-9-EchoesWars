/**
 * @file Pagina "Crea carta".
 */
import { CODICE_CREATO } from '../config.js';
import { richiediAccesso, getLista, creaCarta, caricaImmagineCarta, messaggioErrore } from '../api.js';
import { creaLayout } from '../layout.js';
import { validaCarta } from '../validators.js';
import {
  leggiForm, mostraErrori, attivaValidazioneLive, mostraAvviso, nascondiAvviso, popolaSelect, impostaCaricamento,
} from '../form-utils.js';

richiediAccesso();
creaLayout('carta.html');

const form = document.getElementById('form-carta');
const live = attivaValidazioneLive(form, validaCarta);

/** Carica Eco, Scuola e Tier dal backend. */
async function caricaSelect() {
  for (const [campo, lista] of [['ecoId', 'eco'], ['scuolaId', 'scuole'], ['tierId', 'tier']]) {
    try {
      popolaSelect(form.elements[campo], await getLista(lista));
    } catch (e) {
      popolaSelect(form.elements[campo], []);
      mostraAvviso('errore', `Lista "${lista}" non caricata. ${messaggioErrore(e)}`);
    }
  }
}
caricaSelect();

/**
 * Carta già creata il cui caricamento dell'illustrazione è fallito: serve per riprovare
 * senza creare un duplicato.
 * @type {{id: number, codice: string}|null}
 */
let daCompletare = null;

/**
 * Carica l'illustrazione di una carta già creata.
 * @param {{id: number, codice: string}} carta
 * @param {File} file
 * @param {HTMLButtonElement} bottone
 * @returns {Promise<boolean>} true se il caricamento è riuscito.
 */
async function caricaImmagine(carta, file, bottone) {
  try {
    await caricaImmagineCarta(carta.id, file);
    return true;
  } catch (e) {
    daCompletare = carta;
    bottone.dataset.testo = 'Riprova caricamento immagine';
    mostraAvviso('errore', `Carta creata (codice: ${carta.codice}), ma l’immagine non è stata caricata. ${messaggioErrore(e)} `
      + 'Scegli di nuovo il file e premi “Riprova caricamento immagine”, oppure ricarica la pagina per una nuova carta.');
    return false;
  }
}

form.addEventListener('submit', async (ev) => {
  ev.preventDefault();
  nascondiAvviso();
  const valori = leggiForm(form);
  const bottone = form.querySelector('button[type="submit"]');

  // Secondo tentativo: la carta esiste già, si rifà solo il caricamento dell'immagine.
  if (daCompletare) {
    const errore = valori.artFile ? validaCarta(valori).artFile : 'Scegli il file da caricare.';
    mostraErrori(form, { artFile: errore });
    if (errore) return;
    impostaCaricamento(bottone, true);
    const { codice } = daCompletare;
    const riuscito = await caricaImmagine(daCompletare, valori.artFile, bottone);
    impostaCaricamento(bottone, false);
    if (riuscito) {
      mostraAvviso('successo', `Carta creata correttamente (codice: ${codice}), immagine inclusa.`);
      daCompletare = null;
      bottone.dataset.testo = 'Salva carta';
      bottone.textContent = 'Salva carta';
      form.reset();
      live.azzera();
      mostraErrori(form, {});
    }
    return;
  }

  const errori = validaCarta(valori);
  live.toccaTutti();
  mostraErrori(form, errori);
  if (Object.keys(errori).length) return;
  impostaCaricamento(bottone, true);
  try {
    const creata = await creaCarta(valori);
    const codice = CODICE_CREATO(creata);
    // L'illustrazione è un secondo passaggio: serve l'id della carta appena creata.
    if (valori.artFile && !(await caricaImmagine({ id: creata.id, codice }, valori.artFile, bottone))) return;
    mostraAvviso('successo', `Carta creata correttamente${codice ? ` (codice: ${codice})` : ''}.`);
    form.reset();
    live.azzera();
    mostraErrori(form, {});
  } catch (e) {
    if (e.campi) mostraErrori(form, e.campi); // errori del server sotto il campo giusto
    mostraAvviso('errore', messaggioErrore(e));
  } finally {
    impostaCaricamento(bottone, false);
  }
});
