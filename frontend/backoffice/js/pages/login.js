/**
 * @file Pagina di accesso admin.
 */
import { login, getToken, messaggioErrore, sessioneScaduta } from '../api.js';
import { leggiForm, mostraErrori, mostraAvviso, nascondiAvviso, impostaCaricamento } from '../form-utils.js';

const form = document.getElementById('form-login');
if (getToken()) window.location.href = 'carta.html';
if (sessioneScaduta()) mostraAvviso('errore', 'Sessione scaduta: accedi di nuovo.');

form.addEventListener('submit', async (ev) => {
  ev.preventDefault();
  nascondiAvviso();
  const v = leggiForm(form);
  const errori = {};
  if (!v.utente) errori.utente = 'Inserisci l’email.';
  if (!v.password) errori.password = 'Inserisci la password.';
  mostraErrori(form, errori);
  if (Object.keys(errori).length) return;
  const bottone = form.querySelector('button[type="submit"]');
  impostaCaricamento(bottone, true);
  try {
    await login(v.utente, v.password);
    window.location.href = 'carta.html';
  } catch (e) {
    mostraAvviso('errore', e.status === 401 || e.status === 403 ? 'Credenziali non corrette.' : messaggioErrore(e));
  } finally {
    impostaCaricamento(bottone, false);
  }
});
