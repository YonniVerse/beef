import { advance, between, find, findAll, followPin, moveThrough, type Scene } from './scroll';

/** Place d'une photo sur le jour de son repas : décalage, échelle et angle dans la petite pile. */
function placeOnDay(shot: HTMLElement, calendar: HTMLElement, order: number) {
    const day = find(calendar, `[data-day="${shot.dataset['shot']}"]`);
    const board = find(document, '.board').getBoundingClientRect();
    const cell = day.getBoundingClientRect();
    const parent = find(document, '.album').getBoundingClientRect();
    const centerX =
        parent.left - board.left + shot.offsetLeft - find(document, '.album').offsetLeft + shot.offsetWidth / 2;
    const centerY =
        parent.top - board.top + shot.offsetTop - find(document, '.album').offsetTop + shot.offsetHeight / 2;
    return {
        x: cell.left - board.left + cell.width / 2 - centerX,
        y: cell.top - board.top + cell.height / 2 - centerY,
        scale: (cell.width * 0.88) / shot.offsetWidth,
        angle: ((order % 3) - 1) * 7,
    };
}

/** Les photos quittent le calendrier et s'agrandissent jusqu'à former l'album. */
export const memories: Scene = (section) => {
    const calendar = find(section, '[data-calendar]');
    const shots = findAll(section, '[data-shot]');
    const starts = shots.map((shot, index) => placeOnDay(shot, calendar, index));

    return followPin(section, (progress) => {
        calendar.style.opacity = `${1 - advance(progress, [0.2, 0.4])}`;
        shots.forEach((shot, index) => {
            const start = starts[index];
            if (!start) return;
            // Les repas partent dans l'ordre du mois, et les photos d'un même repas ensemble.
            const departure = 0.14 + Math.floor(index / 3) * 0.09;
            const part = moveThrough(progress, [departure, departure + 0.42]);
            const left = 1 - part;
            shot.style.transform = `translate(${start.x * left}px, ${start.y * left}px) scale(${between(start.scale, 1, part)}) rotate(${start.angle * left}deg)`;
        });
    });
};
