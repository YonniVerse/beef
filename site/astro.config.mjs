import { defineConfig } from 'astro/config';

export default defineConfig({
    site: 'https://yonniverse.github.io',
    base: '/beef',
    // Hors de node_modules, sinon chaque npm ci oblige à encoder de nouveau toutes les images.
    cacheDir: './.cache',
    image: { service: { entrypoint: 'astro/assets/services/sharp', config: { avif: { effort: 2 } } } },
    // La version et l'Android minimum se lisent dans le projet Android, un dossier plus haut.
    vite: { server: { fs: { allow: ['..'] } } },
});
