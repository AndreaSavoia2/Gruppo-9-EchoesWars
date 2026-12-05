// filters.js: filtri della pagina Carte
// Riempie le opzioni dei filtri con i dati delle carte già scaricate (nessuna chiamata in più),
// gestisce l'apertura dei menu, "Applica" e "Azzera" e nasconde le carte che non corrispondono.

// I quattro filtri. name = name delle caselle nell'HTML (e id del menu: "filter-" + name);
// codeField / nameField = campi della carta nel backend (il nome ha il suffisso It o En);
// orderField = campo con cui ordinare le opzioni (se manca, si ordina per nome).
const FILTERS = [
  { name: 'school', codeField: 'schoolCode', nameField: 'schoolName', orderField: 'schoolId' },
  { name: 'echo', codeField: 'echoesCode', nameField: 'echoesName', orderField: 'echoesId' },
  { name: 'rarity', codeField: 'tierCode', nameField: 'tierName', orderField: 'tierLevel' },
  { name: 'ability', codeField: 'effectCode', nameField: 'effectName', orderField: null }
];

// Alcune carte non hanno nessun effetto: per il filtro "Abilità" hanno questo codice
const NO_ABILITY = 'NONE';
const NO_ABILITY_LABEL = {
  it: 'Senza abilità',
  en: 'No ability'
};

/**
 * Una carta con il suo <li> nella pagina.
 * @typedef {Object} CardItem
 * @property {import('./api.js').Card} card - la carta come arriva dal backend
 * @property {HTMLLIElement} element - l'elemento della lista che la contiene
 */

/**
 * Legge la lingua della pagina dall'attributo lang di <html>.
 * @returns {'it'|'en'} 'en' se la pagina è in inglese, altrimenti 'it'
 */
function getLanguage() {
  return document.documentElement.lang === 'en' ? 'en' : 'it';
}

/**
 * Restituisce il codice che una carta ha per un filtro (es. 'ROGUE' per la scuola).
 * Una carta senza effetto ha il codice speciale NO_ABILITY.
 * @param {import('./api.js').Card} card - la carta
 * @param {{codeField: string}} filter - il filtro
 * @returns {string} il codice della carta per quel filtro
 */
function getCode(card, filter) {
  return card[filter.codeField] || NO_ABILITY;
}

/**
 * Raccoglie le opzioni di un filtro dalle carte: una per ogni valore diverso.
 * @param {import('./api.js').Card[]} cards - tutte le carte
 * @param {{codeField: string, nameField: string, orderField: string|null}} filter - il filtro
 * @param {'it'|'en'} lang - la lingua della pagina
 * @returns {{code: string, label: string}[]} le opzioni, già in ordine
 */
function collectOptions(cards, filter, lang) {
  const suffix = lang === 'en' ? 'En' : 'It';
  const found = new Map();

  for (const card of cards) {
    const code = card[filter.codeField];
    // le carte senza effetto non hanno un'opzione "vera": la aggiungiamo dopo
    if (code && !found.has(code)) {
      found.set(code, {
        code: code,
        label: card[filter.nameField + suffix],
        order: filter.orderField ? card[filter.orderField] : 0
      });
    }
  }

  const options = [...found.values()];
  if (filter.orderField) {
    options.sort((a, b) => a.order - b.order);
  } else {
    options.sort((a, b) => a.label.localeCompare(b.label, lang));
  }

  // "Senza abilità" c'è sempre (anche se oggi tutte le carte avessero un effetto), per ultima
  if (filter.name === 'ability') {
    options.push({ code: NO_ABILITY, label: NO_ABILITY_LABEL[lang] });
  }

  return options;
}

/**
 * Crea una casella di un filtro: <li><label><input type="checkbox"> Nome</label></li>
 * @param {string} name - name della casella (es. 'school')
 * @param {{code: string, label: string}} option - l'opzione
 * @returns {HTMLLIElement} l'elemento creato
 */
function createOption(name, option) {
  const item = document.createElement('li');
  const label = document.createElement('label');
  const input = document.createElement('input');
  input.type = 'checkbox';
  input.name = name;
  input.value = option.code;
  label.append(input, ' ' + option.label);
  item.append(label);
  return item;
}

/**
 * Riempie le liste di opzioni dei quattro filtri.
 * @param {HTMLFormElement} form - il form #filters
 * @param {import('./api.js').Card[]} cards - tutte le carte
 */
function fillOptions(form, cards) {
  const lang = getLanguage();
  for (const filter of FILTERS) {
    const list = form.querySelector('#filter-' + filter.name + ' ul');
    for (const option of collectOptions(cards, filter, lang)) {
      list.append(createOption(filter.name, option));
    }
  }
}

/**
 * Prepara i filtri: riempie le opzioni e collega bottoni e menu.
 * Va chiamata dopo che le carte sono state inserite nella pagina.
 * @param {HTMLFormElement} form - il form #filters
 * @param {CardItem[]} items - le carte con il loro <li>
 * @param {HTMLElement} noResults - il messaggio #no-results
 */
export function setupFilters(form, items, noResults) {
  fillOptions(form, items.map((item) => item.card));

  // i valori scelti e già applicati, per ogni filtro (all'inizio nessuno)
  let applied = {};
  for (const filter of FILTERS) {
    applied[filter.name] = [];
  }

  // i bottoni che aprono e chiudono i menu
  const menuButtons = form.querySelectorAll('button[aria-controls]');

  // il testo di ogni bottone quando il filtro non è attivo (es. "Scuola")
  const baseLabels = new Map();
  for (const button of menuButtons) {
    baseLabels.set(button, button.textContent.trim());
  }

  /**
   * Legge le caselle spuntate in questo momento.
   * @returns {Object<string, string[]>} i valori scelti, per ogni filtro
   */
  function readSelection() {
    const selection = {};
    for (const filter of FILTERS) {
      const checked = form.querySelectorAll('input[name="' + filter.name + '"]:checked');
      selection[filter.name] = [...checked].map((input) => input.value);
    }
    return selection;
  }

  /**
   * Rimette nelle caselle di un menu la scelta già applicata
   * (serve quando si chiude il menu senza premere "Applica").
   * @param {HTMLElement} menu - il fieldset del menu
   */
  function restoreBoxes(menu) {
    for (const input of menu.querySelectorAll('input')) {
      input.checked = applied[input.name].includes(input.value);
    }
  }

  /**
   * Chiude un menu e rimette le caselle come nell'ultima scelta applicata.
   * @param {HTMLButtonElement} button - il bottone del menu
   */
  function closeMenu(button) {
    const menu = form.querySelector('#' + button.getAttribute('aria-controls'));
    menu.hidden = true;
    button.setAttribute('aria-expanded', 'false');
    restoreBoxes(menu);
  }

  /** Chiude tutti i menu. */
  function closeAllMenus() {
    for (const button of menuButtons) {
      closeMenu(button);
    }
  }

  /**
   * Apre il menu di un bottone (chiudendo gli altri) oppure lo chiude se era già aperto.
   * @param {HTMLButtonElement} button - il bottone premuto
   */
  function toggleMenu(button) {
    const wasOpen = button.getAttribute('aria-expanded') === 'true';
    closeAllMenus();
    if (!wasOpen) {
      form.querySelector('#' + button.getAttribute('aria-controls')).hidden = false;
      button.setAttribute('aria-expanded', 'true');
    }
  }

  /**
   * Aggiorna il testo dei bottoni dei menu in base alla scelta applicata.
   * Una scelta: "Scuola: Mago". Più scelte: "Scuola (2)". Nessuna: il testo di partenza.
   * Il bottone con un filtro attivo prende data-selected, che lo stile usa per il colore oro.
   */
  function updateChips() {
    for (const button of menuButtons) {
      const name = button.getAttribute('aria-controls').replace('filter-', '');
      const chosen = applied[name];
      const baseLabel = baseLabels.get(button);

      if (chosen.length === 0) {
        button.textContent = baseLabel;
        button.removeAttribute('data-selected');
        continue;
      }

      if (chosen.length === 1) {
        // il nome dell'opzione è il testo della sua etichetta
        const input = form.querySelector('input[name="' + name + '"][value="' + chosen[0] + '"]');
        button.textContent = baseLabel + ': ' + input.parentElement.textContent.trim();
      } else {
        button.textContent = baseLabel + ' (' + chosen.length + ')';
      }
      button.setAttribute('data-selected', '');
    }
  }

  /**
   * Mostra solo le carte che corrispondono alla scelta.
   * Dentro lo stesso filtro vale "o"; tra filtri diversi vale "e".
   * Se non ne resta nessuna compare #no-results.
   */
  function applyFilters() {
    applied = readSelection();
    let visibleCount = 0;

    for (const item of items) {
      const matches = FILTERS.every((filter) => {
        const chosen = applied[filter.name];
        return chosen.length === 0 || chosen.includes(getCode(item.card, filter));
      });
      item.element.hidden = !matches;
      if (matches) {
        visibleCount++;
      }
    }

    noResults.hidden = visibleCount > 0;
    updateChips();
  }

  // click sui bottoni: apri/chiudi un menu, oppure "Azzera" dentro un menu
  form.addEventListener('click', (event) => {
    const button = event.target.closest('button');
    if (!button) {
      return;
    }

    if (button.hasAttribute('aria-controls')) {
      toggleMenu(button);
    } else if (button.type === 'reset' && button.closest('fieldset')) {
      // "Azzera" dentro un menu: niente reset nativo (azzererebbe tutti i filtri),
      // togliamo solo le spunte di questo menu e riapplichiamo
      event.preventDefault();
      for (const input of button.closest('fieldset').querySelectorAll('input')) {
        input.checked = false;
      }
      applyFilters();
    }
  });

  // "Azzera tutti i filtri" (il bottone fuori dai menu): il form si azzera da solo con il
  // reset nativo e noi mostriamo di nuovo tutte le carte. L'evento reset arriva PRIMA che le
  // caselle vengano svuotate: con setTimeout(…, 0) aspettiamo il browser, poi le rileggiamo.
  form.addEventListener('reset', () => {
    setTimeout(applyFilters, 0);
  });

  // "Applica": filtra, chiude i menu e riporta il focus sul bottone del menu
  form.addEventListener('submit', (event) => {
    event.preventDefault();
    const menu = event.submitter.closest('fieldset');
    applyFilters();
    closeAllMenus();
    form.querySelector('[aria-controls="' + menu.id + '"]').focus();
  });

  // Esc chiude il menu aperto e riporta il focus sul suo bottone
  form.addEventListener('keydown', (event) => {
    if (event.key !== 'Escape') {
      return;
    }
    for (const button of menuButtons) {
      if (button.getAttribute('aria-expanded') === 'true') {
        closeMenu(button);
        button.focus();
      }
    }
  });

  // le carte ci sono: i filtri si possono mostrare
  form.hidden = false;
}
