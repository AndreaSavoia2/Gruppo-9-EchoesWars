# Status of the connection with the backend

What the game platform (`frontend/game-app`) uses from the **Management-Service** backend
(`backend` branch, "backend completo v1"). All the paths start with `/api/v1`.

The calls are in the `src/api/*.js` files: every function says whether it is **✅ CONNECTED**
or **⚠️ NOT IN THE BACKEND YET**.

Everything below was tested against the real backend running locally (2 users, matches, challenges, trades).

## ✅ Connected

| Page | Endpoint |
| --- | --- |
| Top bar (name, credits) | `GET /auth/me`, `GET /private/credits/balance` |
| Login, registration | `POST /auth/login`, `POST /auth/register` |
| Automatic token refresh | `GET /auth/csrf`, `POST /auth/refresh` |
| Log out | `POST /auth/logout` |
| Change password | `POST /auth/change-password` |
| Account data ("Modifica dati") | `GET /auth/me`, `GET /auth/sessions`, `POST /auth/logout-all` |
| First login: choice of the starter deck | `GET /private/decks` (empty = first login), `GET /private/starter-decks`, `POST /private/starter-decks/{code}/select` |
| Home | requests + packs + `GET /matches/completed` + `GET /private/missions` (there is no `/dashboard`) |
| Random match | `POST /matchmaking/requests`, `GET /matchmaking/requests/{id}` (every 2 s) |
| Match result, details, battle replay | `GET /matches/{id}` (replay + `cardDefinitions`), `GET /challenges/{challengeId}` (usernames) |
| Match history | `GET /matches/completed` |
| Profile statistics (matches, wins, cards) | counted in the app from `GET /matches/completed`, `GET /private/collections` and the starter deck |
| Echo Trials | `GET /private/missions` (the credits are given automatically: no "claim") |
| Challenge a friend | `GET /private/users?username=`, `POST /challenges`, `GET /challenges/{id}`, `POST /challenges/{id}/cancel` |
| Received challenges | `GET /challenges/received`, `POST /challenges/{id}/accept` (`{ deckId }`), `POST /challenges/{id}/reject` |
| Collection, card detail | `GET /private/collections` (all the pages) |
| Decks, Choose the deck | `GET /private/decks?status=READY`, `GET /private/decks/{id}` |
| Starter deck | `GET /private/decks/{id}` with `deckType: "STARTER"` → shown read-only (the backend does not allow to edit it) |
| Create deck | `POST /private/decks` |
| Edit deck | `PUT /private/decks/{id}` ⚠️ blocked by CORS (see below) |
| Delete deck | `DELETE /private/decks/{id}` ⚠️ blocked by CORS (see below) |
| Shop | `GET /private/packs`, `POST /private/packs/{id}/purchases` |
| Packs | `GET /private/packs/purchases/unopened`, `GET .../legendary-guarantee-progress`, `POST .../open` |
| Friends: add | `POST /private/friendships/requests/{username}` |
| Received friend requests | `GET /private/friendships/requests/received` |
| Accept / decline a friend request | `POST /private/friendships/requests/{id}/accept`, `.../reject` |
| Remove a friend | `DELETE /private/friendships/{id}` ⚠️ blocked by CORS (see below) |
| Trades | `GET /private/trades/eligibility`, `.../incoming`, `.../outgoing`, `GET /private/trades`, `GET /private/trades/{id}`, `POST /private/trades`, `POST .../{id}/accept`, `.../reject`, `.../cancel` |
| Card data in trades | `GET /public/catalogs` (the trades have only the card ids) |
| Convert duplicates (10 copies → credits) | `POST /private/collections/cards/{id}/convert` |
| Edit avatar | `PUT /auth/me/selected-avatar` ⚠️ blocked by CORS (see below) |

## 🃏 Card images

The card is drawn in layers by `GameCard.jsx`, all the images come from the backend (`CardResponse`):

| Layer | Field |
| --- | --- |
| Illustration | `illustrationUrl` |
| Frame (one per rarity) | `frameUrl` |
| Echo colour | `frameMaskUrl` (white shape) painted with `echoesColor` |
| Icons | `schoolIconMobileUrl`, `echoesIconMobileUrl` |

The colour is painted with an SVG filter and not with CSS `mask-image`: `mask-image` needs CORS headers
on the image server, the SVG `<image>` does not.

## 🔧 Known limits of the backend (for information)

1. **CORS: `PUT` and `DELETE` are missing.** `CorsConfig.ALLOWED_METHODS` only contains `GET` and `POST`:
   from the browser it is not possible to edit/delete decks, remove friends, cancel a random search or choose the avatar.
2. **CORS: origins.** In the backend `.env`: `CORS_ALLOWED_ORIGINS` must contain the address of the React app.
3. **Registration answers 500** (`POST /auth/register`): Hibernate "null identifier" on `PlayerRating`.
   In `UserService.register` the line `.userId(savedUser.getId())` conflicts with `@MapsId`.

## ⏳ Not in the backend yet

These pages do not call the backend: they show "Presto disponibile" (coming soon).
The expected request/response shapes are written in the JSDoc of each function.

| Feature | What is missing | File |
| --- | --- | --- |
| **Friend list** | `GET /private/friendships` → `[{ friendshipId, friendUserId, friendUsername, friendsSince }]` (accepted friendships, where the user is requester or recipient). Today you find a friend by username (`GET /private/users`). When it exists: `FRIEND_LIST_READY = true` | `friends.js` |
| **Consecutive logins** | the whole feature | `progress.js` |
| **Forgot password** | `POST /auth/forgot-password`, `POST /auth/reset-password` (proposal in `docs/login.md`) | `auth.js` |
| **Avatars** | the list of avatars with their images | `profile.js` |
| Match history | opponent name in `/matches/completed` (today the list shows the deck used) | `progress.js` |
| Trades | the friend's collection: you can ask any card, the backend refuses it if the friend does not own it | `trades.js` |
