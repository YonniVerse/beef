import type { ImageMetadata } from 'astro';

export type CaptureKey =
    | 'repas'
    | 'repas-nuit'
    | 'somme'
    | 'somme-nuit'
    | 'budget'
    | 'budget-nuit'
    | 'tirage'
    | 'tirage-nuit'
    | 'menu-avant'
    | 'menu-apres'
    | 'plan'
    | 'plan-nuit';

const files = import.meta.glob<{ default: ImageMetadata }>('../captures/*.webp', { eager: true });

export function findCapture(key: CaptureKey): ImageMetadata {
    const file = files[`../captures/${key}.webp`];
    if (!file) throw new Error(`Capture absente : ${key}`);
    return file.default;
}

/** Repères dans la longue capture du menu, en part de sa hauteur. À remesurer si la capture change. */
export const menuRows = { count: 12, first: 684 / 2856, height: 180 / 2856 };
