import { fileURLToPath, URL } from 'node:url'
import { defineConfig, loadEnv } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '')
  // 后端地址：局域网/云端部署时通过 VITE_API_TARGET 指定
  const apiTarget = env.VITE_API_TARGET || 'http://localhost:8080'

  return {
    plugins: [vue()],
    resolve: {
      alias: {
        '@': fileURLToPath(new URL('./src', import.meta.url))
      }
    },
    server: {
      port: 5173,
      host: true,
      open: true,
      // 允许通过内网穿透域名访问（localhost.run / cpolar / ngrok 等）
      allowedHosts: true,
      proxy: {
        '/api': {
          target: apiTarget,
          changeOrigin: true
        }
      }
    },
    build: {
      chunkSizeWarningLimit: 2000,
      // 输出目录清理交给构建脚本（PowerShell），避免受限环境下 node 批量删除被拦截
      emptyOutDir: false
    }
  }
})
