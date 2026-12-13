import { defineConfig } from "vitest/config";
import react from "@vitejs/plugin-react";

// In development, the backend runs in Quarkus dev mode. The proxy puts both
// under one address, so the session cookie works without cross-site settings.
// The proxy keeps the browser's Host header, from which the backend builds
// the login's redirect address; a plain URL here would replace it.
const backend = { target: "http://localhost:8080", changeOrigin: false };

export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    strictPort: true,
    proxy: {
      "/api": backend,
      "/login": backend,
      "/logout": backend,
    },
  },
  test: {
    environment: "jsdom",
    setupFiles: ["src/test/setup.ts"],
    include: ["src/**/*.test.{ts,tsx}"],
  },
});
