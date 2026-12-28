import { advance, between, find, findAll, followPin, moveThrough, settleIn, type Scene } from './scroll';

/** Moment où chaque carte se retourne. Le silence est plus long avant la dernière. */
const FLIPS: [number, number][] = [
    [0.14, 0.3],
    [0.28, 0.44],
    [0.42, 0.58],
    [0.66, 0.82],
];

export const reveal: Scene = (section) => {
    const photo = find(section, '[data-photo]');
    const shade = find(section, '[data-shade]');
    const cards = findAll(section, '[data-card]');
    const average = find(section, '[data-average]');

    return followPin(section, (progress) => {
        photo.style.transform = `scale(${between(1.18, 1, progress)})`;
        shade.style.opacity = `${between(0.68, 0.9, advance(progress, [0, 0.2]))}`;
        cards.forEach((card, index) => {
            const turn = moveThrough(progress, FLIPS[index] ?? [0, 1]);
            const lift = 1 + 0.09 * Math.sin(Math.PI * turn);
            card.classList.toggle('is-hidden', turn < 0.5);
            card.style.transform = `scale(${lift}) rotateY(${180 - 180 * turn}deg)`;
        });
        const told = settleIn(progress, [0.84, 0.95]);
        average.style.opacity = `${told}`;
        average.style.transform = `scale(${between(0.94, 1, told)})`;
    });
};
