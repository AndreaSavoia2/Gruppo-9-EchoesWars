/**
 * @file Client HTTP verso il backend e gestione della sessione admin.
 */
import { API_BASE_URL, ENDPOINTS, LOGIN, CAMPI, METODO_AGGIORNA, AUTENTICAZIONE } from './config.js';

const CHIAVE_TOKEN = 'backoffice_token';
const CHIAVE_SCADUTA = 'backoffice_sessione_scaduta';
const CHIAVE_CREDENZIALI = 'backoffice_credenziali';
let rinnovoInCorso = null;

/** Campi del form che sono id numerici (select) e vanno inviati come numeri. */
const INTERI = new Set(['ecoId', 'scuolaId', 'tierId']);

/** Errore restituito dal backend (o dalla rete, con status 0). */
export class ApiError extends Error {
  /**
   * @param {number} status Codice HTTP (0 = server non raggiungibile).
   * @param {string} messaggio Messaggio del server, se presente.
   * @param {Object<string,string>} [campi] Errori per campo ({nomeCampo: messaggio}); chiavi del server
   *   finché non passano da {@link tradotto}, poi nomi del form.
   */
  constructor(status, messaggio, campi = {}) {
    super(messaggio);
    this.status = status;
    this.campi = campi;
  }
}

/** @returns {string|null} Token di sessione salvato. */
export function getToken() {
  return sessionStorage.getItem(CHIAVE_TOKEN);
}

/**
 * Cancella la sessione e torna al login.
 * @param {boolean} [scaduta] true se il server ha rifiutato il token (il token dura 15 minuti).
 */
export function esci(scaduta = false) {
  sessionStorage.removeItem(CHIAVE_TOKEN);
  sessionStorage.removeItem(CHIAVE_CREDENZIALI);
  if (scaduta) sessionStorage.setItem(CHIAVE_SCADUTA, '1');
  window.location.href = 'index.html';
}

/** @returns {boolean} true (una sola volta) se si arriva al login perché la sessione è scaduta. */
export function sessioneScaduta() {
  const scaduta = sessionStorage.getItem(CHIAVE_SCADUTA) === '1';
  sessionStorage.removeItem(CHIAVE_SCADUTA);
  return scaduta;
}

/** Da chiamare all'avvio di ogni pagina protetta: senza token rimanda al login. */
export function richiediAccesso() {
  if (!getToken()) window.location.href = 'index.html';
}

/**
 * Chiamata generica al backend.
 * @param {string} percorso Percorso dell'endpoint.
 * @param {{metodo?: string, corpo?: object|FormData, auth?: boolean}} [opzioni] Un FormData viene inviato come multipart.
 * @returns {Promise<any>} Contenuto di `data` nella busta ResponseApi (null se vuoto).
 * @throws {ApiError}
 */
async function rinnovaSessione() {
  const salvate = sessionStorage.getItem(CHIAVE_CREDENZIALI);
  if (!salvate) return false;
  rinnovoInCorso ??= (async () => {
    try {
      const { utente, password } = JSON.parse(salvate);
      await login(utente, password);
      return true;
    } catch {
      return false;
    } finally {
      rinnovoInCorso = null;
    }
  })();
  return rinnovoInCorso;
}

async function richiesta(percorso, { metodo = 'GET', corpo, auth = true } = {}, tentativoRinnovo = false) {
  const multipart = corpo instanceof FormData; // il browser imposta da solo Content-Type con il boundary
  const headers = multipart ? {} : { 'Content-Type': 'application/json' };
  const cookie = AUTENTICAZIONE === 'cookie';
  if (auth && !cookie && getToken()) headers.Authorization = `Bearer ${getToken()}`;
  let risposta;
  try {
    risposta = await fetch(API_BASE_URL + percorso, {
      method: metodo, headers, body: multipart ? corpo : (corpo ? JSON.stringify(corpo) : undefined),
      credentials: cookie ? 'include' : 'same-origin',
    });
  } catch {
    throw new ApiError(0, '');
  }
  const dati = await risposta.json().catch(() => null);
  if (!risposta.ok) {
    if (risposta.status === 401 && auth) {
      if (!tentativoRinnovo && await rinnovaSessione()) {
        return richiesta(percorso, { metodo, corpo, auth }, true);
      }
      esci(true);
    }
    // Errori del server: { message, error, errors: {campo: messaggio} } (busta ResponseApi)
    throw new ApiError(risposta.status, dati?.message ?? dati?.error ?? '', dati?.errors ?? {});
  }
  return dati?.data ?? null;
}

/**
 * Trasforma i valori del form nel JSON per il backend, usando la mappa di config.js.
 * @param {Object<string,string>} mappa Nome form → nome backend.
 * @param {object} valori Valori letti dal form.
 * @returns {object}
 */
function costruisciPayload(mappa, valori) {
  const payload = {};
  for (const [interno, esterno] of Object.entries(mappa)) {
    const v = valori[interno];
    // Gli id delle select arrivano come stringa: il server si aspetta numeri.
    payload[esterno] = INTERI.has(interno) && v !== '' && v !== null ? Number(v) : v;
  }
  return payload;
}

/**
 * Esegue una chiamata di scrittura e, se fallisce, traduce gli errori per campo
 * dai nomi del server ai nomi del form, così si mostrano sotto il campo giusto.
 * @param {Object<string,string>} mappa Nome form → nome backend.
 * @param {Promise<any>} chiamata
 * @returns {Promise<any>}
 * @throws {ApiError} Con `campi` già nei nomi del form.
 */
async function tradotto(mappa, chiamata) {
  try {
    return await chiamata;
  } catch (e) {
    if (e instanceof ApiError && Object.keys(e.campi).length) {
      const inversa = Object.fromEntries(Object.entries(mappa).map(([f, s]) => [s, f]));
      e.campi = Object.fromEntries(Object.entries(e.campi).map(([k, m]) => [inversa[k] ?? k, m]));
    }
    throw e;
  }
}

/**
 * Login admin: salva il token in sessione.
 * @param {string} utente Email dell'admin.
 * @param {string} password
 * @throws {ApiError}
 */
export async function login(utente, password) {
  const dati = await richiesta(ENDPOINTS.login, {
    metodo: 'POST', auth: false, corpo: { [LOGIN.utente]: utente, [LOGIN.password]: password },
  });
  // Con i cookie non c'è un token da leggere: salviamo solo un segnaposto di "sessione attiva".
  sessionStorage.setItem(CHIAVE_TOKEN, dati?.[LOGIN.token] ?? (AUTENTICAZIONE === 'cookie' ? 'cookie' : ''));
  sessionStorage.setItem(CHIAVE_CREDENZIALI, JSON.stringify({ utente, password }));
}

/**
 * Legge una lista del backend.
 * @param {'eco'|'scuole'|'tier'|'pacchetti'} nome
 * @returns {Promise<Array>}
 */
export async function getLista(nome) {
  return (await richiesta(ENDPOINTS[nome])) ?? [];
}

/** @param {object} valori Valori del form carta. */
export function creaCarta(valori) {
  return tradotto(CAMPI.carta, richiesta(ENDPOINTS.carte, { metodo: 'POST', corpo: costruisciPayload(CAMPI.carta, valori) }));
}

/**
 * Carica (o sostituisce) l'illustrazione di una carta già creata.
 * @param {number} id Id della carta (dalla risposta di creazione).
 * @param {File} file Immagine WebP.
 * @returns {Promise<any>} La carta aggiornata.
 */
export function caricaImmagineCarta(id, file) {
  const corpo = new FormData();
  corpo.append('file', file);
  return richiesta(ENDPOINTS.immagineCarta(id), { metodo: 'PUT', corpo });
}

/** @param {object} valori Valori del form pacchetto. */
export function creaPacchetto(valori) {
  return tradotto(CAMPI.pacchetto, richiesta(ENDPOINTS.creaPacchetto, { metodo: 'POST', corpo: costruisciPayload(CAMPI.pacchetto, valori) }));
}

/**
 * Crea una nuova versione delle regole del pacchetto.
 * @param {string|number} id Id del pacchetto da modificare (va nel body come packageId).
 * @param {object} valori Valori del form (senza nome e descrizione).
 */
export function aggiornaPacchetto(id, valori) {
  const corpo = { packageId: Number(id), ...costruisciPayload(CAMPI.aggiornaPacchetto, valori) };
  return tradotto({ ...CAMPI.aggiornaPacchetto, pacchettoId: 'packageId' },
    richiesta(ENDPOINTS.aggiornaPacchetto, { metodo: METODO_AGGIORNA, corpo }));
}

/**
 * Messaggio comprensibile per un errore del backend.
 * @param {unknown} errore
 * @returns {string}
 */
export function messaggioErrore(errore) {
  if (!(errore instanceof ApiError)) return 'Si è verificato un errore imprevisto.';
  if (errore.status === 0) return 'Server non raggiungibile. Controlla che il backend sia avviato e che CORS ammetta questa origine e il metodo usato (GET, POST, PUT).';
  if (errore.status === 409) return errore.message || 'Le regole del pacchetto non sono valide.';
  if (errore.status === 404) return errore.message || 'Elemento non trovato (Eco, Scuola, Tier o pacchetto).';
  if (errore.status === 403) return 'Non hai i permessi di amministratore.';
  if (errore.status === 400) return errore.message || 'Dati non validi.';
  if (errore.status === 401) return 'Sessione scaduta: accedi di nuovo.';
  return errore.message || `Errore del server (${errore.status}).`;
}
