import { cubicBezier, easeOut, scroll, transform } from 'motion';

export type Stop = () => void;
export type Scene = (section: HTMLElement) => Stop;

const settle = cubicBezier(0.23, 1, 0.32, 1);
const move = cubicBezier(0.77, 0, 0.175, 1);

/** Suit l'avancée d'une section épinglée, de 0 quand elle se fixe à 1 quand elle repart. */
export function followPin(section: HTMLElement, draw: (progress: number) => void): Stop {
    return scroll((progress: number) => draw(progress), { target: section, offset: ['start start', 'end end'] });
}

type Range = [start: number, end: number];

/** Part accomplie d'une étape, avec une arrivée douce. */
export const settleIn = (progress: number, range: Range): number =>
    transform(progress, range, [0, 1], { ease: settle });

/** Part accomplie d'un déplacement à l'écran, qui part et arrive en douceur. */
export const moveThrough = (progress: number, range: Range): number =>
    transform(progress, range, [0, 1], { ease: move });

/** Part accomplie d'une course qui ralentit, comme la bande du tirage. */
export const slowDown = (progress: number, range: Range): number =>
    transform(progress, range, [0, 1], { ease: easeOut });

export const advance = (progress: number, range: Range): number => transform(progress, range, [0, 1]);

export const between = (start: number, end: number, part: number): number => start + (end - start) * part;

export function find(root: ParentNode, selector: string): HTMLElement {
    const element = root.querySelector<HTMLElement>(selector);
    if (!element) throw new Error(`Élément absent : ${selector}`);
    return element;
}

export const findAll = (root: ParentNode, selector: string): HTMLElement[] => [
    ...root.querySelectorAll<HTMLElement>(selector),
];
