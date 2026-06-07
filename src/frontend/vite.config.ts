import { defineConfig } from "vite";
import vue from "@vitejs/plugin-vue";

export default defineConfig({
  plugins: [vue()],
  build: {
    chunkSizeWarningLimit: 900,
    rollupOptions: {
      output: {
        manualChunks(id) {
          if (id.includes("node_modules/vue") || id.includes("node_modules/@vue")) {
            return "vue-runtime";
          }
          if (id.includes("node_modules/ant-design-vue") || id.includes("node_modules/@ant-design")) {
            return "ant-design";
          }
          if (id.includes("/src/pages/")) {
            return "salesintel-pages";
          }
        },
      },
    },
  },
  server: {
    proxy: {
      "/api": {
        target: "http://localhost:8088",
        changeOrigin: true,
      },
    },
  },
});
