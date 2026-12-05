# Project map

What every part of the project is and what every file of the `game-app` is for.

## 1. The main parts of the project

```
Gruppo-9-EchoesWars/
├── backend/
│   ├── Management-Service/   Spring server: users, cards, decks, matches, trades…
│   ├── engine/               game engine: simulates the battle round by round
│   ├── garage/               storage of the card images (S3 compatible)
│   └── docker-compose.yml    starts everything together (database + server + images)
└── frontend/
    ├── game-app/             the game platform (React) ← this folder
    ├── website/              static website
    ├── backoffice/           cards and packs management
    ├── shared/               styles shared by everybody (colours, fonts, spacing)
    └── GIT_RULES.md          branch, commit and Pull Request rules
```

Example, a random match:

```
game-app ── POST /matchmaking/requests ──► Management-Service (finds an opponent)
game-app ── GET /matchmaking/requests/{id} every 2 s ──► "MATCHED", matchId
                                             engine simulates the battle
game-app ── GET /matches/{matchId} ──► result + replay → animated battle
```

| Concept | What it is | Example |
| --- | --- | --- |
| Page | a whole screen with an address | `/collection` → `pages/Collection.jsx` |
| Component | a reusable piece of a screen | `Button.jsx`, used by 30 pages |
| api | the files that talk to the backend | `api/decks.js` |
| Token (JWT) | proves who the user is, sent with every request | saved after the login |
| Context | data shared by all the pages | `UserContext`: name and credits |
| SCSS | the styles, one file per component | `MatchRow.jsx` ↔ `MatchRow.scss` |

## 2. What every file is for

Every `.jsx` file has its `.scss` file next to it, with the same name: it contains only the look of that file.

### Root (`game-app/`)

| File | Purpose |
| --- | --- |
| `package.json` | libraries and commands (`npm run dev`, `npm run build`) |
| `package-lock.json` | exact versions of the libraries (never edited by hand) |
| `vite.config.js` | Vite settings; allows reading `../shared` |
| `index.html` | the only HTML page: React draws everything inside `#root` |
| `.env.example` | template of the `.env` (backend address). The real `.env` is not on git |
| `.gitignore` | what git ignores (`node_modules`, `dist`, `.env`) |
| `README.md` | how to start the app and how it is organised |

### `docs/`

| File | Purpose |
| --- | --- |
| `api-status.md` | what is connected to the backend and what is missing |
| `login.md` | login, registration, token, forgot password |
| `translations.md` | Italian / English texts (`t()`) |
| `project-map.md` | this file |

### `src/` (start)

| File | Purpose |
| --- | --- |
| `main.jsx` | the first file that runs: loads the styles and starts React |
| `App.jsx` | the list of pages: links every address to its page |

### `src/api/` (talk to the backend)

| File | Purpose |
| --- | --- |
| `client.js` | base of all the requests: token, token refresh, errors |
| `token.js` | saves, reads and deletes the token ("Ricordami") |
| `auth.js` | login, registration, forgot password, error messages |
| `backend.js` | translates the backend data (e.g. cards) into the page format; reads paginated lists |
| `user.js` | data of the top bar (name, credits, first login) |
| `profile.js` | profile, statistics, change password, logout, sessions |
| `collection.js` | collection, filters, conversion of duplicates |
| `decks.js` | decks: list, detail, save, delete |
| `starterDecks.js` | the 3 starter decks and the choice at the first login |
| `packs.js` | packs to open, guaranteed legendary progress |
| `shop.js` | shop: packs for sale and purchase |
| `matches.js` | random match (search), result, replay |
| `replay.js` | translates the engine replay into the rounds of the animated battle |
| `challenges.js` | challenges between friends |
| `friends.js` | friends: add, search by username, list (when the backend has it) |
| `requests.js` | received requests (friendship + challenges) |
| `trades.js` | card trades |
| `progress.js` | Echo Trials (missions), match history |
| `dashboard.js` | Home data, from several endpoints |

### `src/pages/`

| File | Address | Shows |
| --- | --- | --- |
| `Login.jsx` | `/login` | login with email and password |
| `Register.jsx` | `/register` | registration |
| `ForgotPassword.jsx` | `/forgot-password` | forgot password + link sent |
| `ResetPassword.jsx` | `/reset-password?token=` | new password from the email link |
| `FirstLogin.jsx` | `/welcome` | welcome + choice of the starter deck |
| `Dashboard.jsx` | `/` | Home |
| `HowToPlay.jsx` | `/play` | random match or friend challenge |
| `ChooseRandomDeck.jsx` | `/play/random` | deck for the random match |
| `SearchOpponent.jsx` | `/play/search/:id` | opponent search |
| `ChooseFriend.jsx` | `/play/friend` | friend to challenge |
| `ChooseChallengeDeck.jsx` | `/play/friend/:userId` | deck for the challenge |
| `ChallengeWaiting.jsx` | `/challenge/:id` | waiting for the friend's answer |
| `AcceptChallenge.jsx` | `/requests/:id/deck` | deck to accept a challenge |
| `Match.jsx` | `/match/:id` | simulation, then result |
| `Replay.jsx` | `/match/:id/battle`, `/replay` | animated battle |
| `MatchDetails.jsx` | `/match/:id/details` | match details |
| `MatchHistory.jsx` | `/history` | match history |
| `EchoTrials.jsx` | `/missions` | Echo Trials |
| `Collection.jsx` | `/collection` | card grid with filters |
| `CardDetail.jsx` | `/collection/card/:id` | one card, conversion, enlarged card |
| `Packs.jsx` | `/collection/packs` | packs to open |
| `Decks.jsx` | `/collection/decks` | list of decks |
| `NewDeck.jsx` | `/collection/decks/new` | step 1: the 2 Echoes |
| `DeckEditor.jsx` | `/collection/decks/…` | step 2: cards; starter deck read-only |
| `Friends.jsx` | `/friends` | friends and friend requests |
| `Requests.jsx` | `/requests` | all the received requests |
| `Trades.jsx` | `/trades` | trades: received, sent, history |
| `NewProposal.jsx` | `/trades/new` | new trade proposal |
| `ConfirmTrade.jsx` | `/trades/:id` | accept or decline a proposal |
| `Shop.jsx` | `/shop` | shop |
| `Profile.jsx` | `/profile` | profile and settings |
| `AccountData.jsx` | `/profile/data` | account data and devices |
| `ChangePassword.jsx` | `/profile/password` | change password |
| `Language.jsx` | `/profile/language` | language |
| `ComingSoonPage.jsx` | any other address | "coming soon" |

### `src/components/`

| File | Purpose |
| --- | --- |
| `AppLayout.jsx` | frame of every app page: background, menus, top bar |
| `AppGuard.jsx` | checks before every page: online, server, first login |
| `TopBar.jsx` | top bar: profile button, name, credits |
| `SidebarNav.jsx` / `BottomNav.jsx` | menu on desktop / on mobile |
| `NotificationDot.jsx` | purple dot on the menu when there is something new |
| `PageHeader.jsx` | title and subtitle of a page |
| `Panel.jsx` | box with a title |
| `AuthLayout.jsx` | frame of login / registration (website navbar + card) |
| `AuthField.jsx` | field of the login / registration forms (eye for passwords) |
| `AuthForm.scss` | styles shared by the login forms (style only) |
| `Button.jsx` | gold / outlined / red button (also as a link: `LinkButton`) |
| `Chip.jsx` | small rounded button with optional dot |
| `PlayButton.jsx` | the big PLAY button |
| `ModeCard.jsx` / `OptionButton.jsx` | game mode choice (desktop / mobile) |
| `LinkRow.jsx` | row of the Profile page |
| `SelectableRow.jsx` | row to select (e.g. a friend) |
| `Tabs.jsx` | pill tabs |
| `Notice.jsx` | coloured notice: info, error, success |
| `ErrorMessage.jsx` / `ErrorScreen.jsx` | error message / full error screen |
| `Modal.jsx` | window over the page |
| `Skeleton.jsx` | pulsing box while loading |
| `ProgressBar.jsx` / `LegendaryProgress.jsx` | progress bar / guaranteed legendary bar |
| `PasswordField.jsx` | password field with "Mostra" (change password) |
| `MatchRow.jsx` / `MissionRow.jsx` | row of a match / of an Echo Trial |
| `MatchDeck.jsx` | deck to choose before a match |
| `DeckPicker.jsx` | the "choose the deck" page, used by 3 pages |
| `card/GameCard.jsx` | the game card drawn in layers |
| `card/CardImage.jsx` | shows a card whatever format it comes in |
| `collection/*` | collection card, tabs, enlarged card, filter |
| `decks/*` | filters of the deck editor (window + logic) |
| `friends/*` | initials avatar, request card |
| `match/*` | simulation screen, "you vs opponent", result |
| `packs/*` | animated pack opening (+ `pack-opening.css`) |
| `replay/*` | battlefield side, field card (+ `battle.css`) |
| `trades/*` | the cards of a trade |

### Other folders of `src/`

| File | Purpose |
| --- | --- |
| `context/UserContext.jsx` | user data shared by all pages; refreshes credits and notifications every 30 s |
| `hooks/useAutoRefresh.js` | reloads data every N seconds while the tab is visible |
| `hooks/useOnline.js` | tells whether there is an internet connection |
| `hooks/useCountDown.js` | makes a number drop one step at a time (battle) |
| `hooks/useRequestAction.js` | accept / decline a request (Requests and Friends) |
| `data/cards.js` | Italian names of Echoes, schools, rarities, effects; card zones |
| `data/echoes.js`, `data/rarity.js` | Echoes and rarity colours (+ their `.scss`) |
| `data/rules.js` | deck and trade rules shown in the counters |
| `data/menu.js` | the 5 menu entries |
| `data/site.js` | links to the static website |
| `i18n/LanguageContext.jsx` | chosen language and `t('key')` |
| `i18n/it.js`, `i18n/en.js` | all the texts in Italian and English |
| `utils/text.js` | readable dates, initials, capital letter |
| `utils/language.js` | reads and saves the chosen language (`?lang=en`) |
| `styles/main.scss` | main style file: shared + base + animations |
| `styles/_base.scss` | removes the browser styles |
| `styles/_animations.scss` | shared animations |
| `styles/_variables.scss` | app-only colours (`v.`) |
| `styles/_text.scss` | text sizes and weights (`t.`) |

### `public/`

Icons (`icons/`, `icons/auth/`, `icons/echoes/`) and page backgrounds (`images/`).
The card images are not here: they come from the backend.

## 3. Where do I change…?

| I want to change… | File |
| --- | --- |
| a text | `src/i18n/it.js` and `en.js` |
| a colour or a spacing | the `.scss` next to the `.jsx` |
| add a page | `src/pages/NewPage.jsx` + its line in `App.jsx` |
| a backend address | the right file in `src/api/` |
| the look of the cards | `src/components/card/GameCard.jsx` |
| what is missing in the backend | `docs/api-status.md` |
