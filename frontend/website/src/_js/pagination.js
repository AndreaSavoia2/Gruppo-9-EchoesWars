// pagination.js: paginazione della pagina Carte
// Il catalogo del backend non si può filtrare (l'endpoint accetta solo pageNumber e pageSize,
// massimo 10), quindi scarichiamo tutte le carte e le impaginiamo qui: 12 carte per pagina.
// Così i filtri lavorano su tutto il catalogo (vedi CLAUDE.md, "Paginazione").

// Quante carte si vedono in una pagina (3 righe da 4 su desktop, 6 righe da 2 su mobile)
const PAGE_SIZE = 12;

// Testo dello stato nelle due lingue ({page} e {total} vengono sostituiti dai numeri).
// I testi di "Precedente" e "Successiva" sono nell'HTML.
const STATUS_TEXT = {
  it: 'Pagina {page} di {total}',
  en: 'Page {page} of {total}'
};

/**
 * Prepara la paginazione: collega i bottoni del <nav> e mostra una pagina di carte alla volta.
 * Le carte fuori dalla pagina corrente restano nell'HTML ma con l'attributo hidden.
 * @param {HTMLElement} nav - il <nav id="pagination"> (bottone indietro, stato, bottone avanti)
 * @param {import('./filters.js').CardItem[]} items - tutte le carte con il loro <li>
 * @param {HTMLElement} noResults - il messaggio #no-results
 * @param {HTMLElement} list - la lista #card-list (serve per tornare in cima al cambio pagina)
 * @returns {{update: function(import('./filters.js').CardItem[]): void}} update riparte dalla
 *   prima pagina con le carte da mostrare (tutte, oppure quelle scelte dai filtri)
 */
export function setupPagination(nav, items, noResults, list) {
  const lang = document.documentElement.lang === 'en' ? 'en' : 'it';
  // i due bottoni sono il primo e l'ultimo <button> del nav (in mezzo c'è il testo dello stato)
  const previousButton = nav.querySelector('button:first-of-type');
  const nextButton = nav.querySelector('button:last-of-type');
  const status = nav.querySelector('p');

  // le carte da impaginare (cambiano quando si applicano i filtri) e la pagina corrente (da 1)
  let shownItems = items;
  let currentPage = 1;

  /**
   * Quante pagine servono per le carte da mostrare (almeno una).
   * @returns {number} il numero di pagine
   */
  function getTotalPages() {
    return Math.max(1, Math.ceil(shownItems.length / PAGE_SIZE));
  }

  /**
   * Mostra le carte della pagina corrente e aggiorna il nav.
   */
  function render() {
    const totalPages = getTotalPages();
    const start = (currentPage - 1) * PAGE_SIZE;
    const pageItems = new Set(shownItems.slice(start, start + PAGE_SIZE));

    for (const item of items) {
      item.element.hidden = !pageItems.has(item);
    }

    // nessuna carta (per esempio filtri troppo stretti): messaggio #no-results
    noResults.hidden = shownItems.length > 0;

    // con una sola pagina il nav non serve
    nav.hidden = totalPages <= 1;
    status.textContent = STATUS_TEXT[lang]
      .replace('{page}', currentPage)
      .replace('{total}', totalPages);
    previousButton.disabled = currentPage === 1;
    nextButton.disabled = currentPage === totalPages;
  }

  /**
   * Cambia pagina, torna all'inizio della lista e, se il bottone premuto si è disattivato
   * (prima o ultima pagina), porta il focus sull'altro bottone per non perderlo.
   * @param {number} step - -1 per la pagina prima, +1 per quella dopo
   * @param {HTMLButtonElement} pressedButton - il bottone premuto
   * @param {HTMLButtonElement} otherButton - l'altro bottone
   */
  function changePage(step, pressedButton, otherButton) {
    currentPage += step;
    render();
    list.parentElement.scrollIntoView();
    if (pressedButton.disabled) {
      otherButton.focus();
    }
  }

  previousButton.addEventListener('click', () => {
    changePage(-1, previousButton, nextButton);
  });
  nextButton.addEventListener('click', () => {
    changePage(1, nextButton, previousButton);
  });

  return {
    /**
     * Riparte dalla prima pagina con le carte indicate.
     * @param {import('./filters.js').CardItem[]} newItems - le carte da mostrare
     */
    update(newItems) {
      shownItems = newItems;
      currentPage = 1;
      render();
    }
  };
}
