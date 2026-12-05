import { defineConfig } from 'vite';
import { resolve } from 'node:path';

export default defineConfig({
  server: { port: 5173, open: true },
  build: {
    rollupOptions: {
      input: {
        index: resolve(__dirname, 'index.html'),
        carta: resolve(__dirname, 'carta.html'),
        pacchetto: resolve(__dirname, 'pacchetto.html'),
        aggiornaPacchetto: resolve(__dirname, 'aggiorna-pacchetto.html'),
      },
    },
  },
});
