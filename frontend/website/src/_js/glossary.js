// glossary.js: ricerca nella pagina Glossario (IT ed EN).
// Mentre si scrive nel campo #search si nascondono i termini che non corrispondono
// e le lettere rimaste senza termini; se non resta niente compare il messaggio #no-results.
// Il confronto non guarda maiuscole né accenti ("e" trova anche "è") e cerca solo nel
// nome del termine (<dt>), non nella definizione. Sotto il campo, un testo dice quanti risultati ci sono
// ("1 risultato", "5 risultati"): è un role="status", quindi lo leggono anche gli screen reader.

// Testo del numero di risultati nelle due lingue ({count} è sostituito dal numero)
const COUNT_TEXT = {
  it: { one: '1 risultato', many: '{count} risultati' },
  en: { one: '1 result', many: '{count} results' }
};

/**
 * Rende un testo confrontabile: minuscolo e senza accenti.
 * Esempio: "Rarità" diventa "rarita".
 * @param {string} text - il testo da normalizzare
 * @returns {string} il testo in minuscolo e senza accenti
 */
function normalize(text) {
  return text
    .normalize('NFD')
    .replace(/[̀-ͯ]/g, '')
    .toLowerCase();
}

/**
 * Elementi e dati della pagina.
 * @typedef {Object} Term
 * @property {HTMLElement} element - la scheda del termine (<div> dentro la <dl>)
 * @property {string} text - il nome del termine, già normalizzato
 */

/**
 * Raccoglie tutti i termini della pagina con il loro testo.
 * @param {HTMLElement} terms - la <section id="terms">
 * @returns {Term[]} i termini
 */
function collectTerms(terms) {
  const result = [];
  for (const element of terms.querySelectorAll('dl > div')) {
    result.push({ element: element, text: normalize(element.querySelector('dt').textContent) });
  }
  return result;
}

/**
 * Mostra solo i termini il cui nome contiene tutte le parole cercate, nasconde le lettere
 * vuote e gestisce il numero di risultati e il messaggio "nessun risultato".
 * @param {string} query - il testo scritto nel campo di ricerca
 * @param {Term[]} items - tutti i termini
 * @param {HTMLElement} terms - la <section id="terms">
 * @param {HTMLElement} noResults - il messaggio #no-results
 * @param {HTMLElement} count - il testo #results-count ("3 risultati")
 */
function filterTerms(query, items, terms, noResults, count) {
  const words = normalize(query).split(/\s+/).filter(Boolean);
  let visibleCount = 0;

  for (const item of items) {
    const matches = words.every((word) => item.text.includes(word));
    item.element.hidden = !matches;
    if (matches) {
      visibleCount++;
    }
  }

  // una lettera si vede solo se ha almeno un termine visibile
  for (const letter of terms.querySelectorAll(':scope > section')) {
    letter.hidden = letter.querySelector('dl > div:not([hidden])') === null;
  }

  noResults.hidden = visibleCount > 0;

  // il numero si scrive solo se si sta cercando e c'è almeno un risultato (senza risultati parla #no-results)
  const text = document.documentElement.lang === 'en' ? COUNT_TEXT.en : COUNT_TEXT.it;
  if (words.length === 0 || visibleCount === 0) {
    count.textContent = '';
  } else if (visibleCount === 1) {
    count.textContent = text.one;
  } else {
    count.textContent = text.many.replace('{count}', visibleCount);
  }
  // senza risultati anche il titolo "Termini del gioco" resterebbe solo: lo nascondiamo con il resto
  terms.hidden = visibleCount === 0;
}

/**
 * Prepara la pagina: collega il campo di ricerca e il form.
 */
function init() {
  const form = document.getElementById('index');
  const input = document.getElementById('search');
  const terms = document.getElementById('terms');
  const noResults = document.getElementById('no-results');
  const count = document.getElementById('results-count');
  if (!form || !input || !terms || !noResults || !count) {
    return;
  }

  const items = collectTerms(terms);

  // si filtra a ogni lettera scritta (e quando si svuota il campo con la "x" del type="search")
  input.addEventListener('input', () => {
    filterTerms(input.value, items, terms, noResults, count);
  });

  // "Cerca" o Invio: senza questo il form ricaricherebbe la pagina con ?search=...
  form.addEventListener('submit', (event) => {
    event.preventDefault();
    filterTerms(input.value, items, terms, noResults, count);
  });
}

init();
