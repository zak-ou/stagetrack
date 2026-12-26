import {defineConfig} from "vite";
import tailwind from "@tailwindcss/vite";

export default defineConfig({
  plugins:[tailwind()],
  build:{rollupOptions:{
    input:{popup:"popup.html",worker:"src/background/worker.ts",content:"src/content/index.ts"},
    output:{entryFileNames:"[name].js"}
  }}
});
