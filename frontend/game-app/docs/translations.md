# Translations (Italian / English)

The pages do not contain the texts directly: they ask for them with `t('key')`.

```jsx
import { useLanguage } from '../i18n/LanguageContext'

const { t } = useLanguage()
<h1>{t('login.title')}</h1>                          // "Accedi" or "Log in"
<p>{t('register.passwordHint', { min: 12 })}</p>     // "Almeno 12 caratteri." / "At least 12 characters."
```

| File | What it contains |
| --- | --- |
| `src/i18n/it.js` | Italian texts |
| `src/i18n/en.js` | English texts (same keys) |
| `src/i18n/LanguageContext.jsx` | `LanguageProvider`, `useLanguage()` → `{ t, label, language, locale, changeLanguage }` |
| `src/i18n/translate.js` | `translate()` and `translateValue()` for the files that are not components (`api/`, `utils/`, `data/`) |
| `src/utils/language.js` | which language to use and where it is saved |

## Adding a text
1. Add the key in **both** `it.js` and `en.js`, e.g. `'shop.title': 'Negozio'` / `'shop.title': 'Shop'`.
2. In the page: `t('shop.title')`.

A key missing in `en.js` shows the Italian text, so a page can be translated a bit at a time.

## Which language is used
1. `?lang=it` or `?lang=en` in the address: the static website adds it to its "Accedi" / "Log in" links
   (e.g. `http://localhost:5173/login?lang=en`). The choice is saved.
2. The language saved in the browser (last choice).
3. The browser language (English if the browser is in English, otherwise Italian).

The user can change it any time in Profile → Language.

## Game values: `label()`
Inside the app some values stay in Italian (they are used in filters, colours and comparisons):
rarity, Echo, school, effect names, sort options. They are translated only when they are shown:

```jsx
const { label } = useLanguage()
<span>{label(card.rarity)}</span>          // "Rara" → "Rare" in English
deck.echoes.map(label).join(' + ')        // "Dominio + Oblio" → "Dominion + Oblivion"
```

Their keys start with `value.` (e.g. `'value.Rara': 'Rare'`).

## Texts outside the components
In `api/`, `utils/` and `data/` there is no hook, so they use `translate()`:

```js
import { translate } from '../i18n/translate'
translate('api.deckPoints', { count: 90, total: 98 })   // "90/98 punti" or "90/98 points"
```

## Lists defined outside a component
Tabs, steps and similar lists written at the top of a file contain the **key**, and the page
translates it when it shows it:

```jsx
const tabs = [{ id: 'all', label: 'matchHistory.all' }]
<Tabs tabs={tabs.map((tab) => ({ ...tab, label: t(tab.label) }))} />
```

## Data from the backend
Cards and packs arrive with both languages (`nameIt` / `nameEn`, `descriptionIt` / `descriptionEn`):
`api/backend.js` and `api/shop.js` pick the right one.

## Already translated
All the pages. When the language changes in Profile → Language, the whole app changes at once.
