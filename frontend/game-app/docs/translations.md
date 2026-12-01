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
| `src/i18n/LanguageContext.jsx` | `LanguageProvider`, `useLanguage()` → `{ t, language, locale, changeLanguage }` |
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

## Already translated
Menu, top bar, password field, Login, Register, Language page. The other pages still show Italian.
