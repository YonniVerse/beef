import type { ImageMetadata } from 'astro';
import credits from './photos.json';

export type PhotoKey = keyof typeof credits;

const files = import.meta.glob<{ default: ImageMetadata }>('../photos/*.webp', { eager: true });

export function findPhoto(key: PhotoKey): { image: ImageMetadata; label: string } {
    const file = files[`../photos/${key}.webp`];
    if (!file) throw new Error(`Photo absente : ${key}`);
    return { image: file.default, label: credits[key].label };
}

export const photoCredits = Object.values(credits);
