// ==========================================================================
// CONFIGURAZIONE DI VITE – sito statico (frontend/website)
//
// Vite funziona anche senza configurazione, con regole pensate per un'app
// con una sola pagina. Qui scriviamo solo ciò che nel nostro sito è diverso.
// Documentazione: https://vite.dev/config/
// ==========================================================================

// defineConfig: funzione di Vite che "avvolge" la configurazione.
// Non cambia nulla nel funzionamento, ma fa suggerire le opzioni all'editor.
import { defineConfig } from 'vite';

// resolve: funzione di Node.js che costruisce un percorso completo
// partendo da più pezzi (es. cartella del progetto + "src/index.html").
import { resolve } from 'node:path';

// Plugin che permette di usare il tag <load src="..." /> nelle pagine
// per inserire header e footer (partial in src/partials/).
import injectHTML from 'vite-plugin-html-inject';

// Cartella in cui si trova questo file (frontend/website).
// Serve per costruire i percorsi delle pagine qui sotto.
const projectDir = import.meta.dirname;

export default defineConfig({
  // ROOT: dove si trovano i file sorgente del sito (pagine, stili, js).
  // Di default sarebbe la cartella di questo file: noi le teniamo in src/.
  root: 'src',

  // PUBLIC DIR: file copiati così come sono nel sito finale, senza elaborarli
  // (robots.txt, sitemap.xml, favicon...). Il percorso parte dalla root (src/),
  // per questo c'è "../": la cartella public/ sta accanto a src/.
  publicDir: '../public',

  build: {
    // OUT DIR: dove Vite mette il sito finale quando si lancia "npm run build".
    // Anche qui "../" perché la cartella dist/ sta accanto a src/.
    outDir: '../dist',

    // Svuota dist/ prima di ogni build, così non restano file vecchi.
    // Serve dirlo esplicitamente perché dist/ è fuori dalla root.
    emptyOutDir: true,

    rollupOptions: {
      // INPUT: l'elenco delle pagine del sito.
      // In sviluppo (npm run dev) Vite apre qualsiasi pagina, ma nella build
      // include SOLO quelle elencate qui. Ogni pagina nuova va aggiunta qui.
      // Formato:  nome: resolve(projectDir, 'src/percorso/index.html'),
      // Il nome è libero, ma deve essere unico.
      input: {
        // --- Italiano ---
        home: resolve(projectDir, 'src/index.html'),
        regolamento: resolve(projectDir, 'src/regolamento/index.html'),
        echiEScuole: resolve(projectDir, 'src/echi-e-scuole/index.html'),
        carte: resolve(projectDir, 'src/carte/index.html'),
        glossario: resolve(projectDir, 'src/glossario/index.html'),
        chiSiamo: resolve(projectDir, 'src/chi-siamo/index.html'),
        faq: resolve(projectDir, 'src/faq/index.html'),
        privacy: resolve(projectDir, 'src/privacy/index.html'),
        terminiCondizioni: resolve(projectDir, 'src/termini-condizioni/index.html'),
        cookie: resolve(projectDir, 'src/cookie/index.html'),
        notFound: resolve(projectDir, 'src/404.html'),

        // --- Inglese ---
        homeEn: resolve(projectDir, 'src/en/index.html'),
        rulesEn: resolve(projectDir, 'src/en/rules/index.html'),
        echoesAndSchoolsEn: resolve(projectDir, 'src/en/echoes-and-schools/index.html'),
        cardsEn: resolve(projectDir, 'src/en/cards/index.html'),
        glossaryEn: resolve(projectDir, 'src/en/glossary/index.html'),
        aboutUsEn: resolve(projectDir, 'src/en/about-us/index.html'),
        faqEn: resolve(projectDir, 'src/en/faq/index.html'),
        privacyPolicyEn: resolve(projectDir, 'src/en/privacy-policy/index.html'),
        termsConditionsEn: resolve(projectDir, 'src/en/terms-and-conditions/index.html'),
        cookiePolicyEn: resolve(projectDir, 'src/en/cookie-policy/index.html'),
        notFoundEn: resolve(projectDir, 'src/en/404.html'),
      },
    },
  },

  // PLUGIN: capacità in più per Vite.
  plugins: [
    injectHTML(), // abilita <load src="partials/..." /> nelle pagine
  ],
});
