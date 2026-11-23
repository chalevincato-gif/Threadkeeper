import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'
import tailwindcss from '@tailwindcss/vite'
import { fileURLToPath, URL } from 'node:url'

const apiProxyTarget = process.env.VITE_API_PROXY_TARGET ?? 'http://127.0.0.1:8080'
const demoProxy={target:process.env.VITE_DEMO_PROXY_TARGET??'http://127.0.0.1:18081',rewrite:(path:string)=>path.replace(/^\/demo-api/,'/api')}

export default defineConfig({
  plugins: [react(), tailwindcss()],
  // API route names are derived from transport class names in production too.
  build: { rolldownOptions: { output: { keepNames: true } } },
  server: {
    proxy: {
      '/auth': apiProxyTarget,
      '/demo-api':demoProxy,
      '/api': apiProxyTarget,
    },
  },
  preview: { proxy: { '/auth':apiProxyTarget, '/api': apiProxyTarget, '/demo-api':demoProxy } },
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },
})
