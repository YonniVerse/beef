const OFFICIAL_SITE = 'https://beefapp.pages.dev';
const folder = import.meta.env.BASE_URL.replace(/\/$/, '');

/** Adresse d'une page du site, qu'il soit publié à la racine ou dans un dossier. */
export const pathTo = (page: string): string => `${folder}/${page}`;

/** Le site est publié à deux adresses : les moteurs de recherche ne gardent que celle-ci. */
export const officialUrl = (pathname: string): string => OFFICIAL_SITE + pathname.slice(folder.length);
