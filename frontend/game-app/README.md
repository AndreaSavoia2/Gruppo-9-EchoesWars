# Echoes' War · Game platform (game-app)

The game part of Echoes' War: Login and registration, Home, Play (random match and friend challenge),
animated battle, Collection, Decks, Packs, Trades, Friends, Requests, Shop, Profile,
Echo Trials, Match history, First login and error screens.

**Tech stack:** React 19 + Vite + SCSS (with `frontend/shared`) + React Router.

> **Language:** the code, the comments and the docs are in English.
> The texts shown to the user are in Italian and English: see [`docs/translations.md`](docs/translations.md).

## How to start it

```bash
npm install
```

With the real backend (backend Docker running, see `backend/README.md`):

```bash
npm run dev
```

Then open the address shown in the terminal (usually `http://localhost:5173`).

## Configuration (`.env`)

Copy `.env.example`, rename it `.env` and fill it in:

| Variable | What it is for | Example |
| --- | --- | --- |
| `VITE_API_URL` | backend address (ends with `/api/v1`) | `http://localhost:8080/api/v1` |

The `.env` file must **not** be pushed to GitHub (it is already in `.gitignore`).

The **backend** `.env` must also allow the React app:
`CORS_ALLOWED_ORIGINS=http://localhost:5173`

## Connection to the backend

What is connected, what is missing and what must be fixed in the backend:
[`docs/api-status.md`](docs/api-status.md).

The calls are in the `src/api/*.js` files. The backend answers
`{ timestamp, httpStatus, message, data }`: `src/api/client.js` gives the pages only `data`,
and `src/api/backend.js` translates the data (e.g. the cards) into the format used by the pages.

## Login and JWT token

The login and the registration are pages of the app (`/login`, `/register`).
The token lasts 15 minutes: the app refreshes it by itself with the backend refresh cookie.
Everything is explained in [`docs/login.md`](docs/login.md).

## Styles (SCSS)

Every component has its own `.scss` file next to it, with the same name:

```
src/components/MatchRow.jsx    → the component
src/components/MatchRow.scss   → its styles (imported at the top: import './MatchRow.scss')
```

- **Class names** follow BEM: `block__element--modifier`.
  Example: `.match-row` (the row) · `.match-row__label` (a part of it) · `.match-row__outcome--victory` (a variant).
- **Values**: from `frontend/shared/styles` (colours `c.`, spacing `sp.`, breakpoints `bp.`)
  and from `src/styles` (text `t.`, app-only colours `v.`). Example: `color: c.$color-text-primary;`
- **Mobile first**: normal styles are for the phone, `@media (min-width: bp.$bp-desktop)` adds the desktop.
- `src/styles/main.scss` is imported once in `src/main.jsx`: shared fonts and reset + `_base.scss` + `_animations.scss`.

The app needs the `frontend/shared` folder next to it (`vite.config.js` allows Vite to read it).

## Cards

Cards are built in layers: **illustration + frame + Echo colour + icons** (images from the backend)
and on top the **HTML texts** (cost, name, school, echo, effect, ATK, DEF).
This way the values can change during the battle and screen readers can read the card.
Component: `src/components/card/GameCard.jsx`. Frame zones: `src/data/cards.js`.

All the images are **links sent by the backend** (`illustrationUrl`, `frameUrl`, `frameMaskUrl` + `echoesColor`, school/Echo icons): there are no card images in this project.

## Animations

The pack opening and the battle animations are written in plain CSS:
`src/components/packs/pack-opening.css` (classes `opening-…`) and
`src/components/replay/battle.css` (classes `battle-…`).
Both respect the system "reduce motion" setting.

## Structure

```
src/
  api/          backend calls (one file per section) + token
  components/   reusable components (buttons, bars, cards, modals...), each with its .scss file
  context/      user data shared across the whole app
  data/         fixed data (menu, rules, rarities, card frames)
  hooks/        reusable hooks (useOnline, useCountDown, useRequestAction)
  pages/        one page per screen (each with its .scss file)
  styles/       main.scss + base, animations and variables of the app
  utils/        helper functions (dates, initials, language...)
public/
  icons/, images/   icons and background images of the app
docs/
  login.md            how login, registration and the token work
  translations.md     how the Italian / English texts work (t() function)
  api-status.md       what is connected to the backend and what is missing
  project-map.md      what every part of the project and every file is for
```
