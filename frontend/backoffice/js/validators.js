/**
 * @file Regole di validazione dei form. Funzioni pure: ricevono i valori e
 * restituiscono un oggetto { nomeCampo: messaggio }. Vuoto = tutto valido.
 * Devono restare allineate ai controlli del server.
 */
import { REGOLE } from './config.js';

/**
 * @param {*} v
 * @returns {boolean} true se il valore è vuoto.
 */
const vuoto = (v) => v === null || v === undefined || Number.isNaN(v) || String(v).trim() === '';

/**
 * Controlla un numero con limiti opzionali.
 * @param {number|null} v
 * @param {{min?: number, max?: number, intero?: boolean}} [limiti]
 * @returns {string|null} Messaggio d'errore o null.
 */
function numero(v, { min, max, intero = true } = {}) {
  if (vuoto(v)) return 'Campo obbligatorio.';
  if (intero && !Number.isInteger(v)) return 'Inserisci un numero intero.';
  if (min !== undefined && v < min) return `Inserisci un valore di almeno ${min}.`;
  if (max !== undefined && v > max) return `Inserisci un valore non superiore a ${max}.`;
  return null;
}

/**
 * L'illustrazione è facoltativa: se c'è deve essere un WebP entro il limite del server.
 * @param {File|null} file
 * @returns {string|null} Messaggio d'errore o null.
 */
function validaImmagine(file) {
  if (!file) return null;
  if (file.type !== REGOLE.tipoImmagine) return 'Formato non valido: è accettato solo WebP.';
  if (file.size > REGOLE.maxImmagineByte) return `Immagine troppo grande (massimo ${REGOLE.maxImmagineByte / 1024 / 1024} MB).`;
  return null;
}

/**
 * Testi obbligatori (nomi e descrizioni).
 * @param {object} v Valori.
 * @returns {object}
 */
function testiObbligatori(v) {
  const e = {};
  for (const campo of ['nomeIt', 'nomeEn']) { // le descrizioni sono facoltative nel server
    if (vuoto(v[campo])) e[campo] = 'Campo obbligatorio.';
    else if (String(v[campo]).length > REGOLE.maxNome) e[campo] = `Massimo ${REGOLE.maxNome} caratteri.`;
  }
  for (const campo of ['descrizioneIt', 'descrizioneEn']) {
    if (!vuoto(v[campo]) && String(v[campo]).length > REGOLE.maxDescrizione) e[campo] = `Massimo ${REGOLE.maxDescrizione} caratteri.`;
  }
  return e;
}

/**
 * Rimuove dall'oggetto i campi senza messaggio.
 * @param {object} e Oggetto con messaggi o null.
 * @returns {object}
 */
function soloErrori(e) {
  return Object.fromEntries(Object.entries(e).filter(([, msg]) => msg));
}

/**
 * Validazione del form "Crea carta".
 * @param {object} v Valori del form.
 * @returns {Object<string,string>}
 */
export function validaCarta(v) {
  const e = {
    ...testiObbligatori(v),
    attacco: numero(v.attacco, { min: 0, max: REGOLE.maxStat }),
    difesa: numero(v.difesa, { min: 0, max: REGOLE.maxStat }),
    costo: numero(v.costo, { min: 0, max: REGOLE.maxStat }),
    maxCopieMazzo: numero(v.maxCopieMazzo, { min: 1, max: REGOLE.maxCopieMazzo }),
    artFile: validaImmagine(v.artFile),
  };
  if (REGOLE.richiediSelect) {
    for (const s of ['ecoId', 'scuolaId', 'tierId']) if (vuoto(v[s])) e[s] = 'Seleziona un’opzione.';
  }
  return soloErrori(e);
}

/**
 * Validazione dei form pacchetto (creazione e aggiornamento).
 * @param {object} v Valori del form.
 * @param {{aggiorna?: boolean}} [opzioni] In aggiornamento: niente nome/descrizione, serve l'id.
 * @returns {Object<string,string>}
 */
export function validaPacchetto(v, { aggiorna = false } = {}) {
  const e = aggiorna
    ? { pacchettoId: vuoto(v.pacchettoId) ? 'Seleziona il pacchetto da modificare.' : null }
    : testiObbligatori(v); // il codice lo genera il server
  Object.assign(e, {
    numeroCarte: numero(v.numeroCarte, { min: 1 }),
    comuniGarantite: numero(v.comuniGarantite, { min: 0 }),
    rareGarantite: numero(v.rareGarantite, { min: 0 }),
    cicloLeggendaria: numero(v.cicloLeggendaria, { min: 1 }),
    costoCrediti: numero(v.costoCrediti, { min: 1, max: REGOLE.maxCreditiPacchetto }), // TODO: regole più dettagliate da Elena
  });
  if (!e.numeroCarte && !e.comuniGarantite && !e.rareGarantite
      && v.comuniGarantite + v.rareGarantite >= v.numeroCarte) {
    e.comuniGarantite = `Comuni + rare (${v.comuniGarantite + v.rareGarantite}) devono essere meno del numero di carte (${v.numeroCarte}).`;
    e.rareGarantite = e.comuniGarantite;
  }
  // Percentuali (soglie 0-100, intere): per pacchetto, obbligatorie se REGOLE.richiediPercentuali.
  const soglia = (x) => (vuoto(x) ? (REGOLE.richiediPercentuali ? 'Campo obbligatorio.' : null) : numero(x, { min: 0, max: 100 }));
  const pc = soglia(v.percentualeComune);
  const pr = soglia(v.percentualeRara);
  e.percentualeComune = pc;
  e.percentualeRara = pr;
  if (!pc && !pr && !vuoto(v.percentualeComune) && !vuoto(v.percentualeRara)) {
    if (REGOLE.comuneNonMaggioreDiRara && v.percentualeComune > v.percentualeRara) {
      e.percentualeComune = 'La percentuale delle comuni non può essere maggiore di quella delle rare.';
    } else if (!REGOLE.comuneNonMaggioreDiRara && v.percentualeComune < v.percentualeRara) {
      e.percentualeComune = 'La percentuale delle comuni non può essere minore di quella delle rare.';
    }
  }
  return soloErrori(e);
}
