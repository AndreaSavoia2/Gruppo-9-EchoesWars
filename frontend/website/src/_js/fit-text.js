// fit-text.js: riduce i testi lunghi della carta finché entrano nel loro riquadro.
// Le dimensioni sono in "punti" della carta (750 x 1050): 16 punti = 1em, quindi la
// grandezza si scrive in em e cresce o cala insieme alla carta.
// Regole delle specifiche: si scende di 1 punto alla volta e MAI sotto il minimo
// (27 punti per il nome, 22 per gli altri testi). Se al minimo non entra ancora, il testo
// va accorciato nel catalogo: lo segnaliamo in console (il testo intero resta comunque
// nell'etichetta accessibile della carta).

// Minimi (in punti)
const NAME_MIN = 27;
const TEXT_MIN = 22;

// Dimensioni di partenza (in punti): le stesse di _cards.scss
const NAME_START = 40;
const BAND_START = 26;
const EFFECT_START = 25;
const DESCRIPTION_START = 29;

/**
 * Riduce di 1 punto alla volta la grandezza di un testo finché non esce più dal suo riquadro,
 * senza scendere sotto il minimo.
 * @param {HTMLElement} element - l'elemento con il testo
 * @param {number} startSize - grandezza di partenza, in punti
 * @param {number} minSize - grandezza minima, in punti
 * @param {function(): boolean} overflows - vero se il testo esce dal suo riquadro
 * @returns {boolean} vero se il testo ora entra nel riquadro
 */
function shrinkToFit(element, startSize, minSize, overflows) {
  let size = startSize;
  element.style.fontSize = size / 16 + 'em';

  while (overflows() && size > minSize) {
    size--;
    element.style.fontSize = size / 16 + 'em';
  }

  const fits = !overflows();
  if (fits) {
    delete element.dataset.tooLong;
  }
  return fits;
}

/**
 * Segnala in console (una volta sola per elemento) che un testo non entra neanche al minimo.
 * @param {HTMLElement} cardElement - la carta
 * @param {HTMLElement} element - l'elemento con il testo troppo lungo
 */
function warnTooLong(cardElement, element) {
  if (element.dataset.tooLong) {
    return;
  }
  element.dataset.tooLong = 'true';
  console.warn(
    'Testo troppo lungo per la carta "' + cardElement.getAttribute('aria-label').split('.')[0] +
    '": va accorciato nel catalogo: sulla carta è tagliato con "…" (' + element.className + ').'
  );
}

/**
 * Adatta tutti i testi di una carta: nome, scritte della fascia e pergamena.
 * Se la carta è nascosta (larghezza 0) non fa niente: riproverà quando diventa visibile.
 * @param {HTMLElement} cardElement - l'elemento .card
 */
export function fitCardTexts(cardElement) {
  if (!cardElement.clientWidth) {
    return;
  }

  // nome: una riga sola
  const name = cardElement.querySelector('.card__name');
  if (!shrinkToFit(name, NAME_START, NAME_MIN, () => name.scrollWidth > name.clientWidth + 1)) {
    warnTooLong(cardElement, name);
  }

  // "Scuola: ..." ed "Eco: ...": una riga sola
  for (const band of cardElement.querySelectorAll('.card__school, .card__echo')) {
    if (!shrinkToFit(band, BAND_START, TEXT_MIN, () => band.scrollWidth > band.clientWidth + 1)) {
      warnTooLong(cardElement, band);
    }
  }

  // pergamena: il testo (dentro .card__body-inner) non deve essere più alto del riquadro
  const body = cardElement.querySelector('.card__body');
  const inner = body.querySelector('.card__body-inner');
  const bodyStart = body.classList.contains('card__body--effect') ? EFFECT_START : DESCRIPTION_START;
  // si riparte senza taglio: si misura il testo intero
  body.classList.remove('card__body--clamped');
  if (!shrinkToFit(body, bodyStart, TEXT_MIN, () => inner.offsetHeight > body.clientHeight + 1)) {
    clampText(body, inner);
    warnTooLong(cardElement, body);
  }
}

/**
 * Ultima risorsa, quando il testo non entra neanche alla grandezza minima: lo taglia per righe
 * con i puntini "…" (line-clamp nel CSS). Le righe che entrano si calcolano dall'altezza libera.
 * Il testo intero resta nell'etichetta accessibile della carta.
 * @param {HTMLElement} body - la zona della pergamena
 * @param {HTMLElement} inner - il contenitore del testo dentro la pergamena
 */
function clampText(body, inner) {
  // l'ultimo elemento è il testo (dell'effetto o la descrizione); sopra può esserci il nome dell'effetto
  const text = inner.lastElementChild;
  const used = text.getBoundingClientRect().top - inner.getBoundingClientRect().top;
  const lineHeight = parseFloat(getComputedStyle(text).lineHeight);
  const lines = Math.max(1, Math.floor((body.clientHeight - used) / lineHeight));
  text.style.setProperty('--lines', lines);
  body.classList.add('card__body--clamped');
}

/**
 * Adatta i testi della carta subito e poi ogni volta che serve:
 * - quando i font sono stati caricati (prima le misure sarebbero fatte con il font di riserva);
 * - quando la carta cambia larghezza (finestra ridimensionata, carta che da nascosta diventa visibile).
 * Va chiamata dopo che la carta è nella pagina.
 * @param {HTMLElement} cardElement - l'elemento .card
 */
export function watchCardTexts(cardElement) {
  const fit = () => fitCardTexts(cardElement);

  // il primo calcolo costringe il browser a fare il layout e quindi a iniziare a caricare i font
  fit();
  document.fonts.ready.then(fit);
  // alcuni font (es. il corsivo) si caricano solo quando una carta con quel testo diventa visibile
  document.fonts.addEventListener('loadingdone', fit);
  new ResizeObserver(fit).observe(cardElement);
}
