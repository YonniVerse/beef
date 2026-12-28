import gradle from '../../../android/app/build.gradle.kts?raw';

const REPOSITORY = 'https://github.com/YonniVerse/beef';

/** Nom public d'Android pour chaque niveau d'API que l'application peut viser. */
const ANDROID_NAMES: Record<string, string> = { '26': '8', '27': '8.1', '28': '9', '29': '10', '30': '11', '31': '12' };

function readGradle(pattern: RegExp): string {
    const value = pattern.exec(gradle)?.[1];
    if (!value) throw new Error(`Valeur absente du fichier Gradle : ${pattern}`);
    return value;
}

function nameAndroid(apiLevel: string): string {
    const name = ANDROID_NAMES[apiLevel];
    if (!name) throw new Error(`Version d'Android inconnue pour l'API ${apiLevel}`);
    return name;
}

export const release = {
    // Passe à true avec la première version publiée : la page affiche alors le téléchargement et l'installation.
    isPublished: false,
    repository: REPOSITORY,
    // GitHub redirige vers la dernière version publiée. Le fichier joint doit toujours s'appeler beef.apk.
    downloadUrl: `${REPOSITORY}/releases/latest/download/beef.apk`,
    version: readGradle(/versionName\s*=\s*"([^"]+)"/),
    minimumAndroid: nameAndroid(readGradle(/minSdk\s*=\s*(\d+)/)),
    // Mesuré sur l'APK de version non signé du 28 décembre 2026, à relever à chaque publication.
    sizeInMegabytes: 27,
};
