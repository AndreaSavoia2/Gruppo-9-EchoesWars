import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

export default defineConfig({
  plugins: [react()],
  server: {
    fs: {
      // The styles use frontend/shared (outside this folder): Vite must be allowed to read it
      allow: ['..'],
    },
  },
})
