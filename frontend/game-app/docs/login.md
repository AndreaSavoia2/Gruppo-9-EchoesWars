# Login and token

The login is **inside the React app**: pages `/login` and `/register`.

> The token is created by the **Spring backend** in `POST /api/v1/auth/login`.
> The app only saves it and sends it with every request.

## The flow

```
LOGIN PAGE (/login)                      SPRING BACKEND
1. the user types email and password
2. POST /auth/login { email, password }  ──►  checks and creates the token
                                               (+ refresh cookie, 7 days)
3. receives { accessToken, ... }         ◄──
4. saves the token (key "echoeswar_token") and opens the Home:
   "Ricordami" ticked → localStorage (it stays after closing the browser), not ticked → sessionStorage
```

Registration: `POST /auth/register { username, email, password }` → `201`. The account is **not active yet**:
see "Email check" below. After the first login the app opens the welcome screens (`/welcome`).

## Email check (account activation)

```
REGISTER PAGE (/register)                SPRING BACKEND
1. POST /auth/register                ──►  creates the account (not active) and sends an email
2. shows "Controlla la tua email"           with the link  <address of the app>/verify-email?token=...
3. the user opens the link → /verify-email?token=...
4. GET /auth/verify-email?token=...   ──►  activates the account → 200 (400 if not valid / expired / used)
5. "Profilo attivato" → /login?reason=verified
```

| Endpoint | Body | Answer |
| --- | --- | --- |
| `GET /auth/verify-email?token=...` | - | `200` · `400` token not valid, expired or already used |
| `POST /auth/resend-verification` | `{ "email": "..." }` | `200`, also when the email does not exist |

- Login before the check → `401`: the Login page also says "Ti sei appena registrato? Prima conferma l'email"
  and offers "Invia di nuovo l'email di conferma" (it uses the email written in the form).
- Link not valid → the page `/verify-email` asks the email and sends a new link.
- Backend `.env`: `EMAIL_VERIFICATION_URL=http://localhost:5173/verify-email` and
  `PASSWORD_RESET_URL=http://localhost:5173/reset-password`, so the links in the emails open the app.
- In local the emails do not really leave: they arrive in **Mailpit**, open http://localhost:8025.

## What the app does

| Situation | What happens |
| --- | --- |
| The app is opened without a token | it goes to `/login` |
| Every request to the backend | it adds the header `Authorization: Bearer <token>` |
| The backend answers **401** (token expired, it lasts 15 minutes) | it asks for a new token with the refresh cookie (`/auth/csrf` + `/auth/refresh`) and repeats the request |
| The token cannot be refreshed (e.g. after 7 days) | it deletes the token and goes to `/login?reason=expired` |
| The user presses **Esci** (log out) | `POST /auth/logout`, deletes the token, `/login?reason=logout` |
| "Esci da tutti i dispositivi" | `POST /auth/logout-all`, deletes the token, `/login?reason=logout` |
| The user **changes the password** | the backend closes the sessions → `/login?reason=password` |

Files: `src/api/auth.js` (login, register, email check, password reset), `src/api/token.js` (save / read / delete the token),
`src/api/client.js` (adds the token, refreshes it), `src/pages/Login.jsx`, `src/pages/Register.jsx`, `src/pages/VerifyEmail.jsx`.

## What is needed from the backend
- `POST /auth/login`, `POST /auth/register`, `GET /auth/verify-email`, `POST /auth/resend-verification`,
  `POST /auth/password-reset/request`, `POST /auth/password-reset/confirm`, `POST /auth/refresh`, `GET /auth/csrf`, `POST /auth/logout`, `POST /auth/logout-all`
- CORS: in the backend `.env` `CORS_ALLOWED_ORIGINS=http://localhost:5173` (the React app), with `credentials` allowed (needed for the refresh cookie)

## Security rules
- **Never** save the password: only the token goes in `localStorage` / `sessionStorage`.
- Online, the app must use **https**.

## Forgot password

Two pages of the app (outside the login):

| Page | What it does |
| --- | --- |
| `/forgot-password` | the user writes the email → "Link inviato" (link sent) |
| `/reset-password?token=...` | opened from the link in the email: new password + confirmation → `/login?reason=reset` |

**Link to put in the email** (the backend builds it):

```
<address of the app>/reset-password?token=<token>
e.g. http://localhost:5173/reset-password?token=abc123
```

Endpoints (`src/api/auth.js`):

| Endpoint | Body | Answer |
| --- | --- | --- |
| `POST /auth/password-reset/request` | `{ "email": "..." }` | `200`, also when the email does not exist (nobody can find out which emails are registered) |
| `POST /auth/password-reset/confirm` | `{ "token": "...", "newPassword": "..." }` | `200` (it also closes the open sessions) · `400` if the token is not valid or expired |

