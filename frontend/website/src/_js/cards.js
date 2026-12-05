// cards.js: script della pagina Carte
// Scarica le carte (api.js), costruisce ogni carta (card.js), riempie #card-list,
// collega i filtri (filters.js), la paginazione (pagination.js) e il dettaglio (card-detail.js).

import { fetchAllCards } from './api.js';
import { createCard, createLabel, getLanguage } from './card.js';
import { setupDetail } from './card-detail.js';
import { setupFilters } from './filters.js';
import { setupPagination } from './pagination.js';
import { watchCardTexts } from './fit-text.js';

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
 * Gli elementi della pagina Carte.
 * @typedef {Object} PageElements
 * @property {HTMLElement} list - la lista #card-list
 * @property {HTMLElement} status - il contenitore #cards-status (messaggi di stato)
 * @property {HTMLElement} noResults - il messaggio #no-results
 * @property {HTMLFormElement} filters - il form #filters
 * @property {HTMLElement} pagination - il <nav id="pagination">
 * @property {function(import('./api.js').Card): void} openDetail - apre il dettaglio di una carta
 */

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
 * Inserisce nella lista un <li> per ogni carta: la carta (solo disegno) e, sopra, un bottone
 * trasparente che la copre tutta e apre il dettaglio. Il bottone ha come etichetta accessibile
 * tutti i dati della carta (la carta disegnata è aria-hidden).
 * @param {import('./api.js').Card[]} cards - le carte da mostrare
 * @param {HTMLElement} list - la lista #card-list
 * @param {function(import('./api.js').Card): void} openDetail - apre il dettaglio di una carta
 * @returns {import('./filters.js').CardItem[]} ogni carta con il suo <li> (serve a filtri e paginazione)
 */
function showCards(cards, list, openDetail) {
  const lang = getLanguage();
  const items = [];
  for (const card of cards) {
    const element = document.createElement('li');
    const cardElement = createCard(card);
    const button = document.createElement('button');
    button.type = 'button';
    button.setAttribute('aria-haspopup', 'dialog');
    button.setAttribute('aria-label', createLabel(card, lang));
    button.addEventListener('click', () => {
      openDetail(card);
    });
    element.append(cardElement, button);
    list.append(element);
    // i testi lunghi si riducono per entrare nei loro riquadri (serve la carta già nella pagina)
    watchCardTexts(cardElement);
    items.push({ card, element });
  }
  return items;
}

/**
 * Scarica le carte e le mostra. Gestisce lo stato di caricamento,
 * l'errore (API che non risponde, con il bottone per riprovare) e la lista vuota (#no-results).
 * Filtri e paginazione compaiono solo se le carte sono arrivate (e ce n'è almeno una).
 * Si può richiamare più volte: ogni chiamata riparte da zero.
 * @param {PageElements} page - gli elementi della pagina
 * @param {{loading: string, error: string, retry: string}} messages - i testi nella lingua della pagina
 * @returns {Promise<void>}
 */
async function loadCards(page, messages) {
  // durante il caricamento: messaggio visibile, lista "occupata", filtri e paginazione nascosti
  showMessage(page.status, messages.loading, 'status');
  page.list.setAttribute('aria-busy', 'true');
  page.noResults.hidden = true;
  page.filters.hidden = true;
  page.pagination.hidden = true;

  let cards;
  try {
    cards = await fetchAllCards();
  } catch (error) {
    // i dettagli tecnici restano in console: all'utente basta sapere cosa fare
    console.error('Errore nel caricamento delle carte:', error.message);
    page.list.setAttribute('aria-busy', 'false');

    showMessage(page.status, messages.error, 'alert');
    const retryButton = document.createElement('button');
    retryButton.type = 'button';
    retryButton.textContent = messages.retry;
    retryButton.addEventListener('click', () => {
      loadCards(page, messages);
    });
    page.status.append(retryButton);
    return;
  }

  // caricamento finito: togliamo il messaggio di stato
  page.status.replaceChildren();
  page.status.removeAttribute('role');
  page.list.setAttribute('aria-busy', 'false');

  // nessuna carta: mostriamo il messaggio #no-results (nell'HTML è nascosto con hidden)
  if (cards.length === 0) {
    page.noResults.hidden = false;
    return;
  }

  // le carte sono nella pagina: la paginazione ne mostra 12 alla volta, i filtri
  // (che mostrano il form) le restringono e la paginazione riparte dalla prima pagina
  const items = showCards(cards, page.list, page.openDetail);
  const pagination = setupPagination(page.pagination, items, page.noResults, page.list);
  pagination.update(items);
  setupFilters(page.filters, items, pagination.update);
}

/**
 * Prepara la pagina: trova gli elementi, sceglie la lingua e avvia il caricamento.
 */
function init() {
  const list = document.getElementById('card-list');
  const lang = document.documentElement.lang === 'en' ? 'en' : 'it';

  const page = {
    list: list,
    status: createStatus(list),
    noResults: document.getElementById('no-results'),
    filters: document.getElementById('filters'),
    pagination: document.getElementById('pagination'),
    openDetail: setupDetail(document.getElementById('card-detail'))
  };

  loadCards(page, MESSAGES[lang]);
}

init();
