// api.js: contiene solo la chiamata al backend (nessun codice che tocca la pagina)

// indirizzo dell'endpoint pubblico del catalogo (non serve il login)
const CATALOG_URL = 'http://localhost:8080/api/v1/public/catalogs';

// il backend accetta al massimo 10 carte per pagina
const PAGE_SIZE = 10;

/**
 * Una carta come arriva dal backend.
 * I campi dell'effetto sono vuoti se la carta non ha un effetto.
 * @typedef {Object} Card
 * @property {number} id
 * @property {string} code
 * @property {string} nameIt - nome in italiano
 * @property {string} nameEn - nome in inglese
 * @property {string} descriptionIt
 * @property {string} descriptionEn
 * @property {number} attack
 * @property {number} defense
 * @property {number} cost
 * @property {string} illustrationUrl - illustrazione (strato 1)
 * @property {string} frameUrl - cornice della rarità (strato 2)
 * @property {string} frameMaskUrl - maschera per lo strato colore (strato 3)
 * @property {number} echoesId
 * @property {string} echoesCode
 * @property {string} echoesColor - colore dell'Eco
 * @property {string} echoesNameIt
 * @property {string} echoesNameEn
 * @property {string} echoesIconDeskUrl
 * @property {string} echoesIconMobileUrl
 * @property {number} schoolId
 * @property {string} schoolCode
 * @property {string} schoolNameIt
 * @property {string} schoolNameEn
 * @property {string} schoolIconDeskUrl
 * @property {string} schoolIconMobileUrl
 * @property {number} tierLevel
 * @property {string} tierCode
 * @property {string} tierNameIt
 * @property {string} tierNameEn
 * @property {string} effectCode
 * @property {string} effectNameIt
 * @property {string} effectNameEn
 * @property {string} effectDescriptionIt
 * @property {string} effectDescriptionEn
 */

/**
 * Una pagina del catalogo (il campo "data" della risposta del backend).
 * @typedef {Object} CatalogPage
 * @property {Card[]} content - le carte di questa pagina
 * @property {number} totalPages - quante pagine ci sono in tutto
 * @property {number} totalElements - quante carte ci sono in tutto
 * @property {number} currentPage - numero della pagina (parte da 0)
 */

/**
 * Scarica UNA pagina del catalogo e controlla che la risposta sia valida.
 * @param {number} pageNumber - numero della pagina da scaricare (parte da 0)
 * @returns {Promise<CatalogPage>} la pagina scaricata
 * @throws {Error} se la rete non funziona o la risposta non è valida
 */
async function fetchPage(pageNumber) {
  const url =
    CATALOG_URL +
    '?pageNumber=' + pageNumber +
    '&pageSize=' + PAGE_SIZE +
    '&sortBy=nameIt' +
    '&direction=ASC';

  let response;
  try {
    response = await fetch(url);
  } catch (error) {
    // fetch fallisce solo se non riesce a raggiungere il server (rete, backend spento, CORS)
    throw new Error('Impossibile contattare il server delle carte.');
  }

  // response.ok è false se lo stato HTTP non è 2xx (per esempio 404 o 500)
  if (!response.ok) {
    throw new Error('Il server ha risposto con errore ' + response.status + '.');
  }

  let json;
  try {
    json = await response.json();
  } catch (error) {
    throw new Error('La risposta del server non è un JSON valido.');
  }

  // controlliamo che i dati che ci servono ci siano davvero
  const data = json.data;
  if (!data || !Array.isArray(data.content) || typeof data.totalPages !== 'number') {
    throw new Error('La risposta del server non ha il formato atteso.');
  }

  return data;
}

/**
 * Scarica tutte le carte del catalogo, scorrendo le pagine una dopo l'altra.
 * @returns {Promise<Card[]>} l'elenco di tutte le carte
 * @throws {Error} se una qualsiasi richiesta fallisce o la risposta non è valida
 */
export async function fetchAllCards() {
  // la prima pagina ci dice anche quante pagine ci sono in tutto
  const firstPage = await fetchPage(0);
  const allCards = [...firstPage.content];

  // scarichiamo le pagine rimanenti (dalla 1 fino a totalPages - 1)
  for (let pageNumber = 1; pageNumber < firstPage.totalPages; pageNumber++) {
    const page = await fetchPage(pageNumber);
    allCards.push(...page.content);
  }

  return allCards;
}
