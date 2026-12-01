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

Registration: `POST /auth/register { username, email, password }` → `201`, then the app logs in
straight away and opens the welcome screens (`/welcome`).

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

Files: `src/api/auth.js` (login, register), `src/api/token.js` (save / read / delete the token),
`src/api/client.js` (adds the token, refreshes it), `src/pages/Login.jsx`, `src/pages/Register.jsx`.

## What is needed from the backend
- ✅ `POST /auth/login`, `POST /auth/register`, `POST /auth/refresh`, `GET /auth/csrf`, `POST /auth/logout`, `POST /auth/logout-all`
- CORS: in the backend `.env` `CORS_ALLOWED_ORIGINS=http://localhost:5173` (the React app), with `credentials` allowed (needed for the refresh cookie)

## ⚠️ Security rules
- **Never** save the password: only the token goes in `localStorage` / `sessionStorage`.
- Online, the app must use **https**.
