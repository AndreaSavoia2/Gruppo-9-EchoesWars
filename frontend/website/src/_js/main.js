// main.js: script comune a tutte le pagine del sito.
// 1. Menu hamburger su mobile (apre e chiude il pannello con i link).
// 2. Voce attiva della navbar (aria-current="page" sul link della pagina in cui siamo).
// 3. Pulsante "Torna su" fisso in basso a destra (compare dopo aver scorso una schermata).

// Nome accessibile del bottone ☰ nelle due lingue: cambia con lo stato del menu
const MENU_LABELS = {
  it: { open: 'apri il menu', close: 'chiudi il menu' },
  en: { open: 'open the menu', close: 'close the menu' }
};

/**
 * Prepara il menu hamburger: il bottone apre e chiude la lista dei link.
 * Il CSS mostra la lista solo quando il bottone ha aria-expanded="true" (vedi _header.scss),
 * quindi qui si cambia solo quell'attributo e il nome del bottone.
 * Il menu si chiude con Esc (il focus torna sul bottone), con un clic fuori dalla navbar,
 * con un clic su un link e quando lo schermo diventa largo (desktop: il menu è sempre visibile).
 */
function setupMenu() {
  const button = document.getElementById('button-menu');
  if (!button) {
    return;
  }

  const nav = button.parentElement;
  const labels = document.documentElement.lang === 'en' ? MENU_LABELS.en : MENU_LABELS.it;
  const desktop = window.matchMedia('(min-width: 64em)'); // 64em = bp-desktop

  /**
   * Apre o chiude il menu.
   * @param {boolean} open - vero per aprirlo, falso per chiuderlo
   */
  function setOpen(open) {
    button.setAttribute('aria-expanded', String(open));
    button.setAttribute('aria-label', open ? labels.close : labels.open);
  }

  function isOpen() {
    return button.getAttribute('aria-expanded') === 'true';
  }

  button.addEventListener('click', () => {
    setOpen(!isOpen());
  });

  // Esc: chiude e riporta il focus sul bottone (altrimenti il focus finirebbe su un link nascosto)
  document.addEventListener('keydown', (event) => {
    if (event.key === 'Escape' && isOpen()) {
      setOpen(false);
      button.focus();
    }
  });

  // clic fuori dalla navbar o su un link del menu: chiude
  document.addEventListener('click', (event) => {
    if (!isOpen()) {
      return;
    }
    if (!nav.contains(event.target) || event.target.closest('a')) {
      setOpen(false);
    }
  });

  // passando a desktop il menu torna a essere sempre visibile: lo stato "aperto" non serve più
  desktop.addEventListener('change', (event) => {
    if (event.matches) {
      setOpen(false);
    }
  });
}

/**
 * Toglie "index.html" e aggiunge la "/" finale, così i percorsi si confrontano alla pari.
 * Esempio: "/carte" e "/carte/index.html" diventano "/carte/".
 * @param {string} path - il percorso (location.pathname o link.pathname)
 * @returns {string} il percorso normalizzato
 */
function normalizePath(path) {
  let result = path.replace(/index\.html$/, '');
  if (!result.endsWith('/')) {
    result += '/';
  }
  return result;
}

/**
 * Mette aria-current="page" sul link della navbar che porta alla pagina in cui siamo.
 * Lo stile (colore e rombi) è in _header.scss.
 */
function markCurrentPage() {
  const currentPath = normalizePath(window.location.pathname);
  const links = document.querySelectorAll('#menu-principale a');

  for (const link of links) {
    if (normalizePath(link.pathname) === currentPath) {
      link.setAttribute('aria-current', 'page');
    }
  }
}

// Nome accessibile del pulsante "Torna su" nelle due lingue
const SCROLL_UP_LABEL = { it: 'Torna su', en: 'Back to top' };

/**
 * Crea il pulsante "Torna su": sta fuori dall'HTML delle pagine perché è uguale ovunque.
 * È nascosto (attributo hidden, quindi non raggiungibile con Tab) finché non si è scorso
 * più di una schermata; al clic riporta in cima. Con prefers-reduced-motion niente scorrimento
 * animato. In cima il focus passa al <body>, così il Tab successivo riparte dal link
 * "Salta al contenuto" invece di perdersi sul pulsante che si nasconde.
 */
function setupScrollUp() {
  const button = document.createElement('button');
  button.type = 'button';
  button.className = 'scroll-up';
  button.hidden = true;
  const label = document.documentElement.lang === 'en' ? SCROLL_UP_LABEL.en : SCROLL_UP_LABEL.it;
  button.setAttribute('aria-label', label);
  button.title = label;
  document.body.append(button);

  const reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)');
  let waiting = false;

  // controlla la posizione al massimo una volta per frame
  function update() {
    waiting = false;
    button.hidden = window.scrollY <= window.innerHeight;
  }

  window.addEventListener('scroll', () => {
    if (!waiting) {
      waiting = true;
      window.requestAnimationFrame(update);
    }
  }, { passive: true });

  button.addEventListener('click', () => {
    window.scrollTo({ top: 0, behavior: reducedMotion.matches ? 'auto' : 'smooth' });
    document.body.tabIndex = -1;
    document.body.focus({ preventScroll: true });
  });

  update();
}

setupMenu();
markCurrentPage();
setupScrollUp();
