/** Adresse d'une page du site, qu'il soit publié à la racine ou dans un dossier. */
export const pathTo = (page: string): string => `${import.meta.env.BASE_URL.replace(/\/$/, '')}/${page}`;
