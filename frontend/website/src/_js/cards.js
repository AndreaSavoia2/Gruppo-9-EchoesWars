// cards.js: script della pagina Carte
// Scarica le carte (api.js), costruisce ogni carta (card.js) e riempie #card-list.

import { fetchAllCards } from './api.js';
import { createCard } from './card.js';

// Messaggi di stato (caricamento ed errore) nelle due lingue.
// [TESTO DA INSERIRE] = testo ancora da avere dai Digital
const MESSAGES = {
  it: {
    loading: '[TESTO DA INSERIRE]',
    error: '[TESTO DA INSERIRE]'
  },
  en: {
    loading: '[TESTO DA INSERIRE]',
    error: '[TESTO DA INSERIRE]'
  }
};

/**
 * Crea il paragrafo che mostra lo stato (caricamento o errore) e lo mette prima della lista.
 * role="status" fa leggere il messaggio agli screen reader senza spostare il focus.
 * @param {HTMLElement} list - la lista #card-list
 * @returns {HTMLParagraphElement} il paragrafo creato
 */
function createStatus(list) {
  const status = document.createElement('p');
  status.id = 'cards-status';
  status.setAttribute('role', 'status');
  list.before(status);
  return status;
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
 * l'errore (API che non risponde) e la lista vuota (#no-results).
 * @returns {Promise<void>}
 */
async function init() {
  const list = document.getElementById('card-list');
  const noResults = document.getElementById('no-results');
  const lang = document.documentElement.lang === 'en' ? 'en' : 'it';
  const messages = MESSAGES[lang];

  // durante il caricamento: messaggio visibile e lista segnata come "occupata"
  const status = createStatus(list);
  status.textContent = messages.loading;
  list.setAttribute('aria-busy', 'true');

  let cards;
  try {
    cards = await fetchAllCards();
  } catch (error) {
    console.error('Errore nel caricamento delle carte:', error.message);
    status.textContent = messages.error;
    list.setAttribute('aria-busy', 'false');
    return;
  }

  // caricamento finito: togliamo il messaggio di stato
  status.remove();
  list.setAttribute('aria-busy', 'false');

  // nessuna carta: mostriamo il messaggio #no-results (nell'HTML è nascosto con hidden)
  if (cards.length === 0) {
    noResults.hidden = false;
    return;
  }

  showCards(cards, list);
}

init();
