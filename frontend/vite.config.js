import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import tailwindcss from '@tailwindcss/vite'

// O resultado do build vai para a pasta que o Spring já serve na porta 8080.
export default defineConfig({
  plugins: [vue(), tailwindcss()],
  define: { global: 'globalThis' },
  build: {
    outDir: '../src/main/resources/static',
    emptyOutDir: true,
  },
  server: {
    proxy: {
      '/usuario': 'http://localhost:8080',
      '/polo': 'http://localhost:8080',
      '/matricula': 'http://localhost:8080',
      '/mensagemchat': 'http://localhost:8080',
      '/ws': { target: 'http://localhost:8080', ws: true },
    },
  },
})
