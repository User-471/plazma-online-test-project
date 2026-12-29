import vue from '@vitejs/plugin-vue'
import { defineConfig } from 'vite'

export default defineConfig({
  plugins: [vue()],
  server: {
    fs: {
      allow: ['.', '../dev_docs/order-sketch.html'],
    },
    proxy: {
      '/api': 'http://127.0.0.1:8080',
      '/materials': 'http://127.0.0.1:8080',
    },
  },
})
