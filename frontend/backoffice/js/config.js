/**
 * @file Configurazione unica del backoffice.
 * Tutto ciò che dipende dal backend è qui: quando arriva Swagger si aggiorna solo questo file.
 * I valori con TODO-BE sono provvisori.
 */

/** URL base delle API (Management-Service, porta 8080). */
export const API_BASE_URL = 'http://localhost:8080';

/** Percorsi degli endpoint, presi dal controller del backend. */
export const ENDPOINTS = {
  login: '/api/v1/auth/login',
  eco: '/api/v1/private/factions',
  scuole: '/api/v1/private/schools',
  tier: '/api/v1/private/tiers',
  pacchetti: '/api/v1/private/packs',            // lista (GET): solo id, codice, nomi e descrizioni (senza regole)
  creaPacchetto: '/api/v1/private/packages',     // POST
  aggiornaPacchetto: '/api/v1/private/packages/pull-rules', // PUT, con packageId nel body
  carte: '/api/v1/private/cards',                // POST
  /** PUT multipart (campo `file`, solo WebP, max 5 MB): carica o sostituisce l'illustrazione di una carta già creata. */
  immagineCarta: (id) => `/api/v1/private/cards/${id}/image`,
};

/** Campi del login e del token nella risposta (data.accessToken). */
export const LOGIN = { utente: 'email', password: 'password', token: 'accessToken' };

/**
 * Come il backend autentica le chiamate dopo il login. TODO-BE: scegliere.
 * 'bearer' = token JWT nell'header Authorization; 'cookie' = cookie di sessione.
 * @type {'bearer'|'cookie'}
 */
export const AUTENTICAZIONE = 'bearer'; // confermato: JWT nell'header Authorization

/** Metodo HTTP per aggiornare un pacchetto (crea una nuova versione delle regole). */
export const METODO_AGGIORNA = 'PUT';

/**
 * Mappa "nome nel form" → "nome nel JSON del backend".
 * Una chiave tolta da qui non viene inviata al server. TODO-BE: nomi esatti.
 */
export const CAMPI = {
  carta: {
    nomeIt: 'nameIt', nomeEn: 'nameEn',
    descrizioneIt: 'descriptionIt', descrizioneEn: 'descriptionEn',
    attacco: 'attack', difesa: 'defense', costo: 'playCost',
    maxCopieMazzo: 'maxCopyDeck',
    // artUrl non si invia: l'illustrazione si carica con un file (vedi ENDPOINTS.immagineCarta)
    ecoId: 'echoesId', scuolaId: 'schoolId', tierId: 'tierId',
  },
  pacchetto: {
    nomeIt: 'nameIt', nomeEn: 'nameEn',
    descrizioneIt: 'descriptionIt', descrizioneEn: 'descriptionEn',
    numeroCarte: 'cardsPerPackage', comuniGarantite: 'guaranteCommonCards',
    rareGarantite: 'guaranteRareCards', cicloLeggendaria: 'cycleLength',
    costoCrediti: 'priceCredits',
    percentualeComune: 'randomCommonThreshold', percentualeRara: 'randomRareThreshold',
  },
  /** Aggiornamento: niente nome e descrizione. Il packageId lo aggiunge api.js. */
  aggiornaPacchetto: {
    numeroCarte: 'cardsPerPackage', comuniGarantite: 'guaranteCommonCards',
    rareGarantite: 'guaranteRareCards', cicloLeggendaria: 'cycleLength',
    costoCrediti: 'priceCredits',
    percentualeComune: 'randomCommonThreshold', percentualeRara: 'randomRareThreshold',
  },
};

/** Come leggere id ed etichetta di un elemento delle liste. TODO-BE. */
export const OPZIONE = {
  valore: (x) => x.id,
  /** Mostra "CODICE – Nome" se il codice esiste (utile per i pacchetti), altrimenti solo il nome. */
  etichetta: (x) => {
    const nome = x.nome ?? x.nomeIt ?? x.name ?? x.nameIt;
    // Solo i pacchetti hanno un codice leggibile (PACK_01); per Eco, Scuola e Tier basta il nome.
    const codice = /^PACK_/i.test(x.code ?? '') ? x.code : null;
    return codice && nome ? `${codice} – ${nome}` : (nome ?? x.code ?? x.id);
  },
};

/** Legge il codice generato dal server nella risposta di creazione. (campo `code`). */
export const CODICE_CREATO = (r) => r?.code ?? r?.codice;

/** Limiti e regole di validazione (devono coincidere con quelli del server). */
export const REGOLE = {
  maxCopieMazzo: 3,
  maxStat: 127,          // attacco, difesa e costo: 0-127 (tipo byte nel server)
  maxCreditiPacchetto: 10000,
  maxNome: 150,
  maxDescrizione: 5000,
  maxImmagineByte: 5 * 1024 * 1024, // limite del server (5 MB)
  tipoImmagine: 'image/webp',       // il server accetta solo WebP
  richiediSelect: true,  // le 3 liste ora esistono
  richiediPercentuali: true, // nel server sono int obbligatori
  /** Regola del server (ValidatePackUtils, restrizioni di Alessia): comune <= rara <= 100. */
  comuneNonMaggioreDiRara: true,
};
