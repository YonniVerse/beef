import type { ImageMetadata } from 'astro';

export type CaptureKey =
    'carte' | 'favoris' | 'tirage' | 'tirage-bande' | 'repas' | 'menu-avant' | 'menu-apres' | 'plan';

const files = import.meta.glob<{ default: ImageMetadata }>('../captures/*.webp', { eager: true });

export function findCapture(key: CaptureKey): ImageMetadata {
    const file = files[`../captures/${key}.webp`];
    if (!file) throw new Error(`Capture absente : ${key}`);
    return file.default;
}

/** Repères dans la longue capture du menu, en part de sa hauteur. À remesurer si la capture change. */
export const menuRows = { count: 12, first: 296 / 1332, height: 84 / 1332 };

/** Dernière fiche de la bande du tirage : sa hauteur et sa place dans l'écran, en points sur un écran de 360. */
export const drawSlip = { height: 380, top: 112 };
