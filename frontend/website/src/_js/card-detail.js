// card-detail.js: il dettaglio di una carta.
// Usa il <dialog id="card-detail"> già scritto nell'HTML (con il bottone "Chiudi"): qui lo si
// riempie con la carta grande e con un pannello di testo con tutti i dati, e lo si apre con
// showModal(). Il browser pensa da solo al focus dentro la finestra, al blocco della pagina
// dietro, alla chiusura con Esc e al ritorno del focus sul bottone della carta.
// Nel pannello c'è il testo dell'effetto INTERO (nella griglia può essere tagliato con "…").

import { createCard, createElement, getLanguage, LABELS, pickText } from './card.js';
import { fitCardTexts } from './fit-text.js';

/** @typedef {import('./api.js').Card} Card */

/**
 * Crea una riga del pannello: etichetta (dt) e valore (dd).
 * @param {HTMLElement} list - la <dl> a cui aggiungere la riga
 * @param {string} label - l'etichetta (es. "Costo")
 * @param {string|number} value - il valore (es. 3)
 */
function addRow(list, label, value) {
  list.append(createElement('dt', '', label));
  list.append(createElement('dd', '', String(value)));
}

/**
 * Riempie il pannello con tutti i dati della carta: nome, dati numerici e testo.
 * @param {HTMLElement} panel - l'<article> del dialog
 * @param {Card} card - la carta
 * @param {'it'|'en'} lang - la lingua della pagina
 */
function fillPanel(panel, card, lang) {
  const labels = LABELS[lang];

  panel.querySelector('h2').textContent = pickText(card, 'name', lang);

  const list = panel.querySelector('dl');
  list.replaceChildren();
  addRow(list, labels.cost, card.cost);
  addRow(list, labels.school, pickText(card, 'schoolName', lang));
  addRow(list, labels.echo, pickText(card, 'echoesName', lang));
  addRow(list, labels.rarity, pickText(card, 'tierName', lang));
  addRow(list, labels.attack, card.attack);
  addRow(list, labels.defense, card.defense);

  // sotto la lista: effetto (titolo + testo) oppure descrizione; si toglie quello della carta precedente
  panel.querySelectorAll('h3, p').forEach((element) => element.remove());
  if (card.effectCode) {
    panel.append(createElement('h3', '', labels.effect + ': ' + pickText(card, 'effectName', lang)));
    panel.append(createElement('p', '', pickText(card, 'effectDescription', lang)));
  } else {
    panel.append(createElement('p', 'description', pickText(card, 'description', lang)));
  }
}

/**
 * Prepara il dialog del dettaglio: collega il bottone "Chiudi" e il clic fuori dalla carta.
 * @param {HTMLDialogElement} dialog - il <dialog id="card-detail">
 * @returns {function(Card): void} la funzione che apre il dettaglio di una carta
 */
export function setupDetail(dialog) {
  const closeButton = dialog.querySelector('button');
  const picture = dialog.querySelector('div');
  const panel = dialog.querySelector('article');
  const lang = getLanguage();

  closeButton.addEventListener('click', () => {
    dialog.close();
  });

  // clic sullo sfondo scuro (fuori dal riquadro del dialog): chiude
  dialog.addEventListener('click', (event) => {
    const box = dialog.getBoundingClientRect();
    const inside = event.clientX >= box.left && event.clientX <= box.right &&
      event.clientY >= box.top && event.clientY <= box.bottom;
    if (!inside) {
      dialog.close();
    }
  });

  // alla chiusura si toglie la carta: non resta a occupare memoria e a ricaricare i font
  dialog.addEventListener('close', () => {
    picture.replaceChildren();
  });

  return function openDetail(card) {
    const cardElement = createCard(card, true);
    picture.replaceChildren(cardElement);
    fillPanel(panel, card, lang);
    dialog.showModal();
    // solo ora la carta ha una larghezza: i testi lunghi si adattano al suo riquadro
    fitCardTexts(cardElement);
  };
}
