import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'
import tailwindcss from '@tailwindcss/vite'
import { fileURLToPath, URL } from 'node:url'

const apiProxyTarget = process.env.VITE_API_PROXY_TARGET ?? 'http://127.0.0.1:8080'

export default defineConfig({
  plugins: [react(), tailwindcss()],
  // API route names are derived from transport class names in production too.
  build: { rolldownOptions: { output: { keepNames: true } } },
  server: {
    proxy: {
      '/auth': apiProxyTarget,
      '/demo-api': apiProxyTarget,
      '/api': apiProxyTarget,
    },
  },
  preview: { proxy: { '/auth':apiProxyTarget, '/api': apiProxyTarget, '/demo-api':apiProxyTarget } },
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },
})
