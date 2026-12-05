# Stili condivisi – come usarli

Variabili, mixin e stili di base comuni a **website**, **game-app** e **backoffice**.
I valori vengono dal Figma (colori e testi) o sono stati definiti per lo sviluppo (spaziature).

## 1. File

| File | Cosa contiene | Genera CSS? |
| --- | --- | --- |
| `main.scss` | Importa font, reset e tipografia | Sì |
| `_fonts.scss` | Cinzel e Inter da `shared/assets/fonts/` | Sì |
| `_reset.scss` | Reset comune, immagini responsive, focus visibile, `.visually-hidden`, riduzione delle animazioni per chi la richiede | Sì |
| `_typography.scss` | Variabili dei testi + stili di `body`, `h1`–`h6`, classi di testo | Sì |
| `_colors.scss` | Variabili dei colori | No |
| `_spacing.scss` | Scala delle spaziature, raggi, mixin responsive | No |
| `_breakpoints.scss` | Breakpoint | No |
| `_buttons.scss` | Bottone oro (`gold-button`) con rombi ai lati del testo | No |

## 2. Come importarli

**Una sola volta**, nel file SCSS principale della tua parte, importa `main.scss`:

```scss
// website/src/styles/main.scss
@use "../../../shared/styles/main";
```

**In ogni file SCSS** in cui ti servono variabili o mixin, importa solo i partial che usi, con il loro namespace:

```scss
@use "../../../shared/styles/colors" as c;
@use "../../../shared/styles/spacing" as sp;
@use "../../../shared/styles/breakpoints" as bp;
@use "../../../shared/styles/typography" as t;
```

Il percorso dipende da dove si trova il tuo file (qui: `website/src/styles/`).

> I font funzionano con **Vite**, che corregge da solo i percorsi dei file nei `url()`. Compilando con il solo comando `sass`, i font non vengono trovati.

## 3. Regole

1. **Mobile first**: gli stili normali sono per il mobile, le media query aggiungono le modifiche per tablet e desktop.
2. **Niente px per testi e spaziature: si usa il rem** (1rem = 16px). Usa le variabili e i mixin. Se serve un valore nuovo, dividi i px del Figma per 16 (24px → 1.5rem) e scrivi i px in un commento.
3. **px solo** per bordi (1–2px), ombre e contorni del focus.
4. **Breakpoint in em**, sempre tramite le variabili `bp.$bp-…`.
5. Un valore usato da **almeno due parti** va aggiunto qui, con una PR `fe-shared/…`.

## 4. Colori (`c.`)

| Variabile | Uso |
| --- | --- |
| `c.$color-bg-primary` | Sfondo pagina |
| `c.$color-bg-secondary` | Navbar, sezioni alternate |
| `c.$color-bg-decorative` | Bottoni, badge, stati attivi |
| `c.$color-border` | Bordi, divisori |
| `c.$color-text-primary` | Testo principale |
| `c.$color-text-secondary` | Sottotitoli, breadcrumb |
| `c.$color-disabled` | Elementi disattivati |
| `c.$color-success` / `-bg` | Vantaggio, conferme |
| `c.$color-error` / `-bg` | Svantaggio, errori |
| `c.$color-info` / `-bg` | Bonus, informazioni |

**Colori degli Echi** (i nomi seguono i codici del backend):

| Variabile | Eco |
| --- | --- |
| `c.$color-dominion` | Dominio |
| `c.$color-wisdom` | Sapienza |
| `c.$color-deception` | Inganno |
| `c.$color-oblivion` | Oblio (nero) |
| `c.$color-oblivion-card` | Oblio **sulla carta** (grigio scuro: il nero coprirebbe la texture della cornice) |

```scss
@use "../../../shared/styles/colors" as c;

.eco-card--dominion {
  border-top: 6px solid c.$color-dominion;
}
```

## 5. Testi (`t.`)

Gli stili di `body`, `h1`, `h2`, `h3` sono già applicati: **basta usare il tag giusto**.
`h1` cambia da solo da 32px (mobile) a 48px (desktop).

Classi pronte:

| Classe | Stile Figma |
| --- | --- |
| `.text-subtitle` | Sottotitolo (18px → 20px su desktop) |
| `.text-strong` | Corpo forte (semibold) |
| `.text-caption` | Didascalia (14px) |

Variabili utili nei componenti: `t.$font-title`, `t.$font-body`, `t.$font-size-button`, `t.$font-weight-medium`, `t.$font-weight-bold`, ecc.

## 6. Spaziature (`sp.`)

### Mixin responsive: da usare per il layout

Cambiano da soli su tablet e desktop.

| Mixin | Cosa fa | Mobile / Tablet / Desktop |
| --- | --- | --- |
| `@include sp.section-space;` | Padding sopra e sotto una sezione | 48 / 64 / 96px |
| `@include sp.page-container;` | Contenitore centrato con margini laterali (max 1200px di contenuto) | margini 20 / 32 / 48px |
| `@include sp.stack(sm);` | Elementi in colonna, spazio piccolo (titolo → sottotitolo) | 8 / 10 / 12px |
| `@include sp.stack(md);` | Elementi in colonna, spazio medio (paragrafo → bottone) | 16 / 20 / 24px |
| `@include sp.stack(lg);` | Elementi in colonna, spazio grande (intestazione → griglia) | 32 / 40 / 48px |
| `@include sp.grid-gap;` | Spazio tra le card di una griglia | 16 / 20 / 24px |
| `@include sp.inline-gap;` | Spazio tra elementi in riga (icona + testo) | 8 / 10 / 12px |
| `@include sp.card-padding;` | Padding interno delle card | 20 / 24 / 28px |
| `@include sp.touch-target;` | Dimensione minima di un elemento cliccabile | 44 / 44 / 48px |

`stack` imposta già `display: flex` e `flex-direction: column`.
`grid-gap` e `inline-gap` impostano solo il `gap`: il `display` lo scegli tu.

### Scala fissa: per i dettagli dei componenti

Uguale su tutti gli schermi.

| Variabile | rem | px |
| --- | --- | --- |
| `sp.$space-3xs` | 0.25 | 4 |
| `sp.$space-2xs` | 0.5 | 8 |
| `sp.$space-xs` | 0.75 | 12 |
| `sp.$space-sm` | 1 | 16 |
| `sp.$space-md` | 1.5 | 24 |
| `sp.$space-lg` | 2 | 32 |
| `sp.$space-xl` | 3 | 48 |
| `sp.$space-2xl` | 4 | 64 |
| `sp.$space-3xl` | 6 | 96 |

Raggi: `sp.$radius-sm` (10px), `sp.$radius-md` (14px), `sp.$radius-lg` (16px), `sp.$radius-pill`.

## 7. Breakpoint (`bp.`)

| Variabile | em | px |
| --- | --- | --- |
| `bp.$bp-tablet` | 48em | 768 |
| `bp.$bp-desktop` | 64em | 1024 |

```scss
.griglia {
  display: grid;
  grid-template-columns: 1fr;

  @media (min-width: bp.$bp-tablet) {
    grid-template-columns: repeat(2, 1fr);
  }

  @media (min-width: bp.$bp-desktop) {
    grid-template-columns: repeat(4, 1fr);
  }
}
```

**I breakpoint servono a cambiare il layout** (colonne, menu). **Le spaziature cambiano da sole** con i mixin.

## 8. Esempio completo

```scss
// website/src/styles/_sezione-echi.scss
@use "../../../shared/styles/colors" as c;
@use "../../../shared/styles/spacing" as sp;
@use "../../../shared/styles/breakpoints" as bp;

.sezione-echi {
  @include sp.section-space;
  background-color: c.$color-bg-secondary;

  &__contenuto {
    @include sp.page-container;
    @include sp.stack(lg);
  }

  &__griglia {
    display: grid;
    grid-template-columns: 1fr;
    @include sp.grid-gap;

    @media (min-width: bp.$bp-tablet) {
      grid-template-columns: repeat(2, 1fr);
    }
  }

  &__card {
    @include sp.card-padding;
    border: 1px solid c.$color-border;
    border-radius: sp.$radius-lg;
    background-color: c.$color-bg-primary;
  }
}
```

## 9. Bottone oro

```scss
@use "../../../shared/styles/buttons" as b;

.mio-bottone {
  @include b.gold-button;
}
```

Il mixin imposta dimensione minima, bordo, gradiente, ombra, font e rombi decorativi. Il colore, i testi e il layout attorno al bottone restano a te.
Disponibili anche `b.$button-light` (oro chiaro del gradiente) e `b.$pill-shadow` (ombra dei bottoni pill).
