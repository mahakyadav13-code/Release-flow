import { defineConfig, loadEnv } from "vite";
import react from "@vitejs/plugin-react";
import path from "node:path";

// https://vitejs.dev/config/
export default defineConfig(({ mode }) => {
  // Read VITE_* and any other vars from .env files in this folder.
  const env = loadEnv(mode, process.cwd(), "");

  // Where the dev server should forward /api requests.
  // Defaults to the deployed Railway backend so the SPA "just works" without
  // any local Spring Boot running. Set DEV_PROXY_TARGET=http://localhost:8090
  // (in frontend/.env.local) to talk to your local backend instead.
  const devProxyTarget =
    env.DEV_PROXY_TARGET?.trim() ||
    "https://web-production-49c6d7.up.railway.app";

  return {
    base: "/",
    plugins: [react()],
    resolve: {
      alias: {
        "@": path.resolve(__dirname, "src"),
      },
    },
    server: {
      port: 5173,
      proxy: {
        "/api": {
          target: devProxyTarget,
          changeOrigin: true,
          secure: true,
        },
      },
    },
  };
});
