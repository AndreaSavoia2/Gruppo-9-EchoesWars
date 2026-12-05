/**
 * @file Funzioni riutilizzabili dai form: lettura valori, errori sotto i campi,
 * avvisi di esito, riempimento delle select.
 */
import { OPZIONE } from './config.js';

/**
 * Legge i valori del form. I campi numerici diventano numeri (null se vuoti), i campi file il File scelto (null se nessuno).
 * @param {HTMLFormElement} form
 * @returns {Object<string,string|number|File|null>}
 */
export function leggiForm(form) {
  const valori = {};
  for (const campo of form.elements) {
    if (!campo.name) continue;
    if (campo.type === 'file') valori[campo.name] = campo.files[0] ?? null;
    else valori[campo.name] = campo.type === 'number'
      ? (campo.value === '' ? null : Number(campo.value))
      : campo.value.trim();
  }
  return valori;
}

/**
 * Mostra (o nasconde, se messaggio è vuoto) l'errore sotto un campo.
 * @param {HTMLFormElement} form
 * @param {string} nome Attributo name del campo.
 * @param {string} [messaggio]
 */
export function mostraErrore(form, nome, messaggio) {
  const campo = form.elements[nome];
  const box = form.querySelector(`[data-errore="${nome}"]`);
  if (!campo || !box) return;
  box.id = `err-${nome}`;
  box.textContent = messaggio || '';
  box.hidden = !messaggio;
  campo.setAttribute('aria-describedby', box.id);
  campo.setAttribute('aria-invalid', messaggio ? 'true' : 'false');
}

/**
 * Aggiorna tutti gli errori del form e porta il focus sul primo campo sbagliato.
 * @param {HTMLFormElement} form
 * @param {Object<string,string>} errori Risultato di un validatore.
 */
export function mostraErrori(form, errori) {
  const nomi = [...form.querySelectorAll('[data-errore]')].map((b) => b.dataset.errore);
  nomi.forEach((nome) => mostraErrore(form, nome, errori[nome]));
  const primo = nomi.find((nome) => errori[nome]);
  if (primo) form.elements[primo].focus();
}

/**
 * Validazione "live": dopo che un campo viene lasciato, il suo errore resta aggiornato mentre si scrive.
 * @param {HTMLFormElement} form
 * @param {(valori: object) => Object<string,string>} validatore
 * @returns {{toccaTutti: Function, azzera: Function}}
 */
export function attivaValidazioneLive(form, validatore) {
  const toccati = new Set();
  const aggiorna = () => {
    const errori = validatore(leggiForm(form));
    toccati.forEach((nome) => mostraErrore(form, nome, errori[nome]));
  };
  form.addEventListener('focusout', (ev) => {
    if (ev.target.name) { toccati.add(ev.target.name); aggiorna(); }
  });
  form.addEventListener('input', (ev) => { if (toccati.has(ev.target.name)) aggiorna(); });
  return {
    toccaTutti: () => [...form.elements].forEach((c) => c.name && toccati.add(c.name)),
    azzera: () => toccati.clear(),
  };
}

/**
 * Mostra un avviso di successo o errore in cima alla pagina.
 * @param {'successo'|'errore'} tipo
 * @param {string} testo
 */
export function mostraAvviso(tipo, testo) {
  const box = document.getElementById('avviso');
  box.className = `avviso avviso-${tipo}`;
  box.textContent = testo;
  box.hidden = false;
  box.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
}

/** Nasconde l'avviso. */
export function nascondiAvviso() {
  document.getElementById('avviso').hidden = true;
}

/**
 * Riempie una select. Se la lista è vuota resta utilizzabile e mostra un testo informativo.
 * @param {HTMLSelectElement} select
 * @param {Array} elementi Elementi restituiti dal backend.
 */
export function popolaSelect(select, elementi) {
  select.length = 1; // mantiene la prima opzione ("Seleziona…")
  if (!elementi.length) { select.options[0].textContent = 'Nessuna opzione disponibile'; return; }
  select.options[0].textContent = 'Seleziona…';
  for (const el of elementi) select.add(new Option(OPZIONE.etichetta(el), OPZIONE.valore(el)));
}

/**
 * Disabilita il pulsante mentre il salvataggio è in corso.
 * @param {HTMLButtonElement} bottone
 * @param {boolean} attivo
 */
export function impostaCaricamento(bottone, attivo) {
  bottone.disabled = attivo;
  bottone.dataset.testo ??= bottone.textContent;
  bottone.textContent = attivo ? 'Salvataggio…' : bottone.dataset.testo;
}
