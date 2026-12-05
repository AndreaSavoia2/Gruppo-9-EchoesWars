// card.js: costruisce l'elemento HTML di UNA carta, a strati (dal basso verso l'alto):
//   1. illustrazione  2. cornice della rarità  3. strato colore (maschera)
//   4. icone di Eco e scuola  5. testi (costo, nome, scuola, Eco, descrizione/effetto, ATK, DEF)
// La posizione di ogni strato è nel CSS (_cards.scss): qui si crea solo l'HTML.

/** @typedef {import('./api.js').Card} Card */

// Dimensioni di riferimento della carta (servono per dichiarare width e height delle immagini)
const CARD_WIDTH = 750;
const CARD_HEIGHT = 1050;

// Dimensione dichiarata delle icone: nella griglia si usano sempre quelle "Mobile" (100x100),
// perché sulla carta sono piccole (la versione "Desk" 400x400 servirà alla vista di dettaglio)
const ICON_SIZE = 100;

// Etichette fisse scritte sulla carta e nell'etichetta accessibile.
const LABELS = {
  it: {
    school: 'Scuola',
    echo: 'Eco',
    rarity: 'Rarità',
    effect: 'Effetto',
    cost: 'Costo',
    attack: 'Attacco',
    defense: 'Difesa',
    illustration: 'ILLUSTRAZIONE'
  },
  en: {
    school: 'School',
    echo: 'Echo',
    rarity: 'Rarity',
    effect: 'Effect',
    cost: 'Cost',
    attack: 'Attack',
    defense: 'Defense',
    illustration: 'ILLUSTRATION'
  }
};

/**
 * Legge la lingua della pagina dall'attributo lang di <html>.
 * @returns {'it'|'en'} 'en' se la pagina è in inglese, altrimenti 'it'
 */
function getLanguage() {
  if (document.documentElement.lang === 'en') {
    return 'en';
  }
  return 'it';
}

/**
 * Sceglie il campo giusto del backend in base alla lingua.
 * Esempio: pickText(card, 'name', 'en') restituisce card.nameEn.
 * @param {Card} card - la carta
 * @param {string} field - nome del campo senza la lingua (es. 'name', 'schoolName', 'effectDescription')
 * @param {'it'|'en'} lang - la lingua della pagina
 * @returns {string} il testo nella lingua scelta
 */
function pickText(card, field, lang) {
  if (lang === 'en') {
    return card[field + 'En'];
  }
  return card[field + 'It'];
}

/**
 * Trasforma un codice del backend in un nome di classe CSS.
 * Esempio: 'DOMINION' diventa 'dominion', 'VERY_RARE' diventa 'very-rare'.
 * @param {string} code - il codice (es. tierCode o echoesCode)
 * @returns {string} il codice in minuscolo e con i trattini
 */
function toClassName(code) {
  return String(code).toLowerCase().replace(/[^a-z0-9]+/g, '-');
}

/**
 * Crea un elemento con una classe e, se serve, un testo.
 * @param {string} tag - il tag (es. 'div', 'p')
 * @param {string} className - la classe CSS
 * @param {string} [text] - il testo dentro l'elemento
 * @returns {HTMLElement} l'elemento creato
 */
function createElement(tag, className, text) {
  const element = document.createElement(tag);
  element.className = className;
  if (text !== undefined) {
    element.textContent = text;
  }
  return element;
}

/**
 * Crea un'immagine decorativa (alt vuoto) con dimensioni dichiarate e caricamento lazy.
 * @param {string} url - l'indirizzo dell'immagine
 * @param {string} className - la classe CSS
 * @param {number} width - larghezza dichiarata
 * @param {number} height - altezza dichiarata
 * @returns {HTMLImageElement} l'immagine creata
 */
function createImage(url, className, width, height) {
  const image = document.createElement('img');
  image.className = className;
  image.src = url;
  image.alt = '';
  image.width = width;
  image.height = height;
  image.loading = 'lazy';
  return image;
}

/**
 * Crea la zona di testo centrale: la descrizione OPPURE l'effetto (nome + testo).
 * @param {Card} card - la carta
 * @param {'it'|'en'} lang - la lingua della pagina
 * @returns {HTMLElement} il blocco di testo
 */
function createBody(card, lang) {
  const body = createElement('div', 'card__body');
  const inner = createElement('div', 'card__body-inner');

  // i campi dell'effetto sono vuoti se la carta non ha un effetto
  if (card.effectCode) {
    body.classList.add('card__body--effect');
    const effectName = LABELS[lang].effect + ': ' + pickText(card, 'effectName', lang);
    inner.append(createElement('strong', 'card__effect-name', effectName));
    inner.append(createElement('p', 'card__effect-text', pickText(card, 'effectDescription', lang)));
  } else {
    inner.append(createElement('p', 'card__description', pickText(card, 'description', lang)));
  }

  body.append(inner);
  return body;
}

/**
 * Costruisce l'etichetta accessibile con tutti i dati della carta.
 * @param {Card} card - la carta
 * @param {'it'|'en'} lang - la lingua della pagina
 * @returns {string} il testo letto dagli screen reader
 */
function createLabel(card, lang) {
  const labels = LABELS[lang];
  const parts = [
    pickText(card, 'name', lang),
    labels.cost + ': ' + card.cost,
    labels.school + ': ' + pickText(card, 'schoolName', lang),
    labels.echo + ': ' + pickText(card, 'echoesName', lang),
    labels.rarity + ': ' + pickText(card, 'tierName', lang),
    labels.attack + ': ' + card.attack,
    labels.defense + ': ' + card.defense
  ];

  if (card.effectCode) {
    parts.push(labels.effect + ': ' + pickText(card, 'effectName', lang) + ' - ' + pickText(card, 'effectDescription', lang));
  } else {
    parts.push(pickText(card, 'description', lang));
  }

  return parts.join('. ');
}

/**
 * Costruisce l'elemento HTML di una carta, con tutti gli strati.
 * @param {Card} card - la carta come arriva dal backend
 * @returns {HTMLElement} l'elemento della carta (non ancora inserito nella pagina)
 */
export function createCard(card) {
  const lang = getLanguage();
  const labels = LABELS[lang];

  // contenitore: role="img" + aria-label = la carta è letta come un'unica immagine con tutti i dati
  const element = createElement('div', 'card');
  element.classList.add('card--tier-' + toClassName(card.tierCode));
  element.classList.add('card--echo-' + toClassName(card.echoesCode));
  element.setAttribute('role', 'img');
  element.setAttribute('aria-label', createLabel(card, lang));

  // UNA sola variabile CSS: il colore dell'Eco (la usa lo strato colore nel CSS).
  // Per Oblio non si imposta: il backend manda il nero #000000, che sulla carta coprirebbe
  // la texture della cornice, quindi il colore lo decide il CSS (.card--echo-oblivion)
  if (card.echoesColor && card.echoesCode !== 'OBLIVION') {
    element.style.setProperty('--card-color', card.echoesColor);
  }

  // senza cornice dal backend: riquadro scuro con bordo dorato (strato 0), testi chiari
  if (!card.frameUrl) {
    element.classList.add('card--no-frame');
    element.append(createElement('span', 'card__box'));
  }

  // strato 1: illustrazione (se manca, un riquadro vuoto)
  if (card.illustrationUrl) {
    element.append(createImage(card.illustrationUrl, 'card__illustration', CARD_WIDTH, CARD_HEIGHT));
  } else {
    element.append(createElement('span', 'card__illustration card__illustration--empty', labels.illustration));
  }

  // strato 2: cornice della rarità
  if (card.frameUrl) {
    element.append(createImage(card.frameUrl, 'card__frame', CARD_WIDTH, CARD_HEIGHT));
  }

  // strato 3: colore dell'Eco, visibile solo dove la maschera (webp con trasparenza) lo permette
  if (card.frameUrl && card.frameMaskUrl) {
    const tint = createElement('span', 'card__tint');
    tint.style.maskImage = 'url("' + card.frameMaskUrl + '")';
    element.append(tint);
  }

  // strato 4: icone di scuola ed Eco (versione Mobile)
  if (card.schoolIconMobileUrl) {
    element.append(createImage(card.schoolIconMobileUrl, 'card__icon card__icon--school', ICON_SIZE, ICON_SIZE));
  }
  if (card.echoesIconMobileUrl) {
    element.append(createImage(card.echoesIconMobileUrl, 'card__icon card__icon--echo', ICON_SIZE, ICON_SIZE));
  }

  // strato 5: testi
  element.append(createElement('span', 'card__cost', card.cost));
  element.append(createElement('span', 'card__name', pickText(card, 'name', lang)));
  element.append(createElement('span', 'card__school', labels.school + ': ' + pickText(card, 'schoolName', lang)));
  element.append(createElement('span', 'card__echo', labels.echo + ': ' + pickText(card, 'echoesName', lang)));
  element.append(createBody(card, lang));
  element.append(createElement('span', 'card__attack', card.attack));
  element.append(createElement('span', 'card__defense', card.defense));

  return element;
}
