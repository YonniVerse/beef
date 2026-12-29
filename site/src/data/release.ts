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
    // À false, la page annonce l'app sans proposer de téléchargement.
    isPublished: true,
    repository: REPOSITORY,
    // GitHub redirige vers la dernière version publiée. Le fichier joint doit toujours s'appeler beef.apk.
    downloadUrl: `${REPOSITORY}/releases/latest/download/beef.apk`,
    version: readGradle(/versionName\s*=\s*"([^"]+)"/),
    minimumAndroid: nameAndroid(readGradle(/minSdk\s*=\s*(\d+)/)),
    // Taille de l'APK publiée, à relever à chaque publication.
    sizeInMegabytes: 28,
};
