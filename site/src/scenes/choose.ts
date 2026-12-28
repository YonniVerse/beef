import { between, find, findAll, followPin, moveThrough, slowDown, type Scene } from './scroll';

/** Champ de recherche, puis bouton « Au hasard » : chaque écran s'ouvre depuis ce qu'on touche. En pour cent, haut, droite, bas, gauche. */
const SEARCH = [10, 20, 83.3, 4.4];
const LUCK = [10.7, 4.4, 82, 51];

const openFrom = (origin: number[], part: number): string =>
    `inset(${origin.map((side) => `${side * (1 - part)}%`).join(' ')} round ${between(24, 38, part)}px)`;

export const choose: Scene = (section) => {
    const steps = findAll(section, '[data-step]');
    const texts = steps.map((step) => find(step, 'p'));
    const [, filters, draw] = steps.map((step) => find(step, '.phone-screen'));
    const reel = find(section, '[data-reel]');
    const strip = find(section, '.reel-strip');
    const unit = reel.offsetWidth / 360;
    // La bande finit quand sa dernière fiche recouvre celle de la capture du tirage.
    const start = Number(section.dataset['slipTop']) * unit - reel.offsetTop;
    const end = start - (strip.offsetHeight - Number(section.dataset['slipHeight']) * unit);

    return followPin(section, (progress) => {
        if (filters) filters.style.clipPath = openFrom(SEARCH, moveThrough(progress, [0.2, 0.36]));
        if (filters) filters.style.visibility = progress > 0.2 ? 'visible' : 'hidden';
        if (draw) draw.style.clipPath = openFrom(LUCK, moveThrough(progress, [0.5, 0.64]));
        if (draw) draw.style.visibility = progress > 0.5 ? 'visible' : 'hidden';
        strip.style.transform = `translateY(${between(start, end, slowDown(progress, [0.6, 0.92]))}px)`;
        reel.style.opacity = progress > 0.92 ? '0' : '1';
        const current = progress < 0.28 ? 0 : progress < 0.57 ? 1 : 2;
        texts.forEach((text, index) => text.toggleAttribute('data-away', index !== current));
    });
};
