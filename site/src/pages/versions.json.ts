import type { APIRoute } from 'astro';
import { releasesFile } from '../data/releases';

export const GET: APIRoute = () =>
    new Response(`${JSON.stringify(releasesFile, null, 2)}\n`, {
        headers: { 'Content-Type': 'application/json; charset=utf-8' },
    });
