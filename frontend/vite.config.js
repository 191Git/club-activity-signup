import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

// 开发端口固定 5173：后端 CORS 只放行这个来源，禁止自动换端口
export default defineConfig({
  plugins: [vue()],
  server: {
    port: 5173,
    strictPort: true,
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true
      }
    }
  }
})
