import rawReleases from './releases.json?raw';

const MAX_CHANGES = 5;
const MAX_CHANGE_LENGTH = 120;

export type Release = {
    version: string;
    versionCode: number;
    date: string;
    changes: string[];
};

export type ReleasesFile = {
    minimumVersionCode: number;
    releases: Release[];
};

function fail(message: string): never {
    throw new Error(`site/src/data/releases.json : ${message}`);
}

function isRecord(value: unknown): value is Record<string, unknown> {
    return typeof value === 'object' && value !== null && !Array.isArray(value);
}

function isIsoDate(value: string): boolean {
    if (!/^\d{4}-\d{2}-\d{2}$/.test(value)) return false;
    const date = new Date(`${value}T00:00:00Z`);
    return !Number.isNaN(date.getTime()) && date.toISOString().slice(0, 10) === value;
}

function readRelease(value: unknown, index: number): Release {
    if (!isRecord(value)) fail(`la version à l'index ${index} n'est pas un objet.`);
    const { version, versionCode, date, changes } = value;
    if (typeof version !== 'string' || version.trim() === '') fail(`version absente à l'index ${index}.`);
    if (typeof versionCode !== 'number' || !Number.isInteger(versionCode) || versionCode < 1) {
        fail(`versionCode invalide pour la version ${version}.`);
    }
    if (typeof date !== 'string' || !isIsoDate(date)) fail(`date invalide pour la version ${version}.`);
    if (!Array.isArray(changes) || changes.length === 0) fail(`la version ${version} n'a aucune phrase.`);
    if (changes.length > MAX_CHANGES) fail(`la version ${version} contient plus de ${MAX_CHANGES} phrases.`);
    if (!changes.every((change) => typeof change === 'string' && change.trim() !== '')) {
        fail(`la version ${version} contient une phrase vide.`);
    }
    if (changes.some((change) => change.length > MAX_CHANGE_LENGTH)) {
        fail(`la version ${version} contient une phrase de plus de ${MAX_CHANGE_LENGTH} caractères.`);
    }
    return { version, versionCode, date, changes };
}

function parseReleases(): ReleasesFile {
    let parsed: unknown;
    try {
        parsed = JSON.parse(rawReleases);
    } catch (error) {
        fail(`fichier JSON mal formé (${error instanceof Error ? error.message : 'erreur inconnue'}).`);
    }
    if (!isRecord(parsed)) fail('le fichier doit contenir un objet.');
    const { minimumVersionCode, releases } = parsed;
    if (typeof minimumVersionCode !== 'number' || !Number.isInteger(minimumVersionCode) || minimumVersionCode < 1) {
        fail('minimumVersionCode doit être un entier positif.');
    }
    if (!Array.isArray(releases) || releases.length === 0) fail('la liste releases doit être non vide.');
    const entries = releases.map(readRelease);
    const isDescending = entries.every((entry, index) => {
        const previous = entries[index - 1];
        return !previous || entry.versionCode < previous.versionCode;
    });
    if (!isDescending) fail('les versionCode doivent être strictement décroissants, du plus récent au plus ancien.');
    return { minimumVersionCode, releases: entries };
}

export const releasesFile = parseReleases();

export const releases = releasesFile.releases;

export function formatReleaseDate(date: string): string {
    return new Intl.DateTimeFormat('fr-FR', {
        day: 'numeric',
        month: 'long',
        year: 'numeric',
        timeZone: 'UTC',
    }).format(new Date(`${date}T00:00:00Z`));
}
