// cards.js: script della pagina Carte
// Scarica le carte (api.js), costruisce ogni carta (card.js) e riempie #card-list.

import { fetchAllCards } from './api.js';
import { createCard } from './card.js';

// Messaggi di stato (caricamento, errore e bottone per riprovare) nelle due lingue.
const MESSAGES = {
  it: {
    loading: 'Caricamento delle carte in corso…',
    error: 'Non riusciamo a mostrare le carte in questo momento. Controlla la connessione e riprova.',
    retry: 'Riprova'
  },
  en: {
    loading: 'Loading cards…',
    error: 'We can\'t show the cards right now. Check your connection and try again.',
    retry: 'Try again'
  }
};

/**
 * Crea il contenitore dei messaggi di stato (caricamento o errore) e lo mette prima della lista.
 * @param {HTMLElement} list - la lista #card-list
 * @returns {HTMLDivElement} il contenitore creato
 */
function createStatus(list) {
  const status = document.createElement('div');
  status.id = 'cards-status';
  list.before(status);
  return status;
}

/**
 * Mostra nel contenitore un messaggio, togliendo quello che c'era prima.
 * role="status" (caricamento) viene letto dagli screen reader con calma;
 * role="alert" (errore) viene letto subito. Il focus non si sposta.
 * @param {HTMLElement} status - il contenitore #cards-status
 * @param {string} text - il testo da mostrare
 * @param {'status'|'alert'} role - il tipo di messaggio
 * @returns {HTMLParagraphElement} il paragrafo creato
 */
function showMessage(status, text, role) {
  const message = document.createElement('p');
  message.textContent = text;
  status.setAttribute('role', role);
  status.replaceChildren(message);
  return message;
}

/**
 * Inserisce nella lista un <li> per ogni carta.
 * @param {import('./api.js').Card[]} cards - le carte da mostrare
 * @param {HTMLElement} list - la lista #card-list
 */
function showCards(cards, list) {
  for (const card of cards) {
    const item = document.createElement('li');
    item.append(createCard(card));
    list.append(item);
  }
}

/**
 * Scarica le carte e le mostra. Gestisce lo stato di caricamento,
 * l'errore (API che non risponde, con il bottone per riprovare) e la lista vuota (#no-results).
 * Si può richiamare più volte: ogni chiamata riparte da zero.
 * @param {HTMLElement} list - la lista #card-list
 * @param {HTMLElement} status - il contenitore #cards-status
 * @param {HTMLElement} noResults - il messaggio #no-results
 * @param {{loading: string, error: string, retry: string}} messages - i testi nella lingua della pagina
 * @returns {Promise<void>}
 */
async function loadCards(list, status, noResults, messages) {
  // durante il caricamento: messaggio visibile e lista segnata come "occupata"
  showMessage(status, messages.loading, 'status');
  list.setAttribute('aria-busy', 'true');
  noResults.hidden = true;

  let cards;
  try {
    cards = await fetchAllCards();
  } catch (error) {
    // i dettagli tecnici restano in console: all'utente basta sapere cosa fare
    console.error('Errore nel caricamento delle carte:', error.message);
    list.setAttribute('aria-busy', 'false');

    showMessage(status, messages.error, 'alert');
    const retryButton = document.createElement('button');
    retryButton.type = 'button';
    retryButton.textContent = messages.retry;
    retryButton.addEventListener('click', () => {
      loadCards(list, status, noResults, messages);
    });
    status.append(retryButton);
    return;
  }

  // caricamento finito: togliamo il messaggio di stato
  status.replaceChildren();
  status.removeAttribute('role');
  list.setAttribute('aria-busy', 'false');

  // nessuna carta: mostriamo il messaggio #no-results (nell'HTML è nascosto con hidden)
  if (cards.length === 0) {
    noResults.hidden = false;
    return;
  }

  showCards(cards, list);
}

/**
 * Prepara la pagina: trova gli elementi, sceglie la lingua e avvia il caricamento.
 */
function init() {
  const list = document.getElementById('card-list');
  const noResults = document.getElementById('no-results');
  const lang = document.documentElement.lang === 'en' ? 'en' : 'it';
  const status = createStatus(list);

  loadCards(list, status, noResults, MESSAGES[lang]);
}

init();
