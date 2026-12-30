import { between, find, findAll, followPin, moveThrough, slowDown, type Scene } from './scroll';

/** Bouton « Trouver où manger », dont part l'écran suivant. En pour cent, haut, droite, bas, gauche. */
const FIND_BUTTON = [91, 5, 2, 5];

/** Plus petite somme proposée par l'app. */
const FIRST_AMOUNT = 20_000;

const openFrom = (origin: number[], part: number): string =>
    `inset(${origin.map((side) => `${side * (1 - part)}%`).join(' ')} round ${between(24, 38, part)}px)`;

/** La somme monte jusqu'au budget, puis chaque écran s'ouvre depuis le bouton du bas. */
export const choose: Scene = (section) => {
    const steps = findAll(section, '[data-step]');
    const texts = steps.map((step) => find(step, 'p'));
    const [, proposal, draw] = steps.map((step) => find(step, '.phone-screen'));
    const amount = find(section, '[data-amount]');
    const budget = Number(section.dataset['budget']);

    const open = (screen: HTMLElement | undefined, part: number) => {
        if (!screen) return;
        screen.style.clipPath = openFrom(FIND_BUTTON, part);
        screen.style.visibility = part > 0 ? 'visible' : 'hidden';
    };

    return followPin(section, (progress) => {
        const counted = Math.round(between(FIRST_AMOUNT, budget, slowDown(progress, [0, 0.14])) / 1000) * 1000;
        amount.textContent = counted.toLocaleString('fr-FR');
        open(proposal, moveThrough(progress, [0.3, 0.46]));
        open(draw, moveThrough(progress, [0.66, 0.82]));
        const current = progress < 0.37 ? 0 : progress < 0.73 ? 1 : 2;
        texts.forEach((text, index) => text.toggleAttribute('data-away', index !== current));
    });
};
