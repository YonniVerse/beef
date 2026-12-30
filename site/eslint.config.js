import js from '@eslint/js';
import { defineConfig } from 'eslint/config';
import astro from 'eslint-plugin-astro';
import tseslint from 'typescript-eslint';

export default defineConfig(
    { ignores: ['dist/', 'dist-cloudflare/', '.astro/', '.cache/'] },
    js.configs.recommended,
    ...tseslint.configs.strict,
    ...astro.configs.recommended,
    {
        rules: {
            'max-lines': ['error', 300],
            'max-lines-per-function': ['error', 40],
            'max-params': ['error', 4],
            'max-depth': ['error', 3],
            'no-console': 'error',
        },
    },
    // Le gabarit d'un composant Astro compte comme une fonction : seule la taille du fichier a un sens.
    { files: ['**/*.astro'], rules: { 'max-lines-per-function': 'off' } },
);
