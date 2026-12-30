import { advance, between, find, findAll, followPin, moveThrough, settleIn, type Scene } from './scroll';

const SCREEN_RADIUS = 38;

/** Place de l'écran du téléphone dans la scène, sans tenir compte des transformations en cours. */
function measure(section: HTMLElement) {
    const stage = find(section, '.stage').getBoundingClientRect();
    const screen = find(section, '.phone-screen').getBoundingClientRect();
    return {
        top: screen.top - stage.top,
        left: screen.left - stage.left,
        right: stage.right - screen.right,
        bottom: stage.bottom - screen.bottom,
        shiftX: screen.left + screen.width / 2 - (stage.left + stage.width / 2),
        shiftY: screen.top + screen.height / 2 - (stage.top + stage.height / 2),
        scale: Math.max(screen.width / stage.width, screen.height / stage.height),
    };
}

/** Le mur de plats se range dans l'écran du téléphone, puis les notes d'un repas le recouvrent. */
export const hero: Scene = (section) => {
    const wall = find(section, '[data-wall]');
    const inner = find(section, '[data-wall-inner]');
    const columns = findAll(section, '[data-wall-column]');
    const phone = find(section, '.phone');
    const capture = find(section, '.hero-capture');
    const top = find(document, '.top');
    const box = measure(section);

    return followPin(section, (progress) => {
        const fold = moveThrough(progress, [0, 0.62]);
        const inset = [box.top, box.right, box.bottom, box.left].map((side) => `${side * fold}px`).join(' ');
        wall.style.clipPath = `inset(${inset} round ${SCREEN_RADIUS * fold}px)`;
        inner.style.transform = `translate(${box.shiftX * fold}px, ${box.shiftY * fold}px) scale(${between(1, box.scale, fold)})`;
        columns.forEach((column, index) => {
            const drift = advance(progress, [0, 0.8]) * 9;
            column.style.transform = `translateY(${index % 2 ? drift - 5 : -drift}%)`;
        });
        phone.style.setProperty('--frame', `${advance(progress, [0.42, 0.6])}`);
        capture.style.clipPath = `inset(${100 - 100 * settleIn(progress, [0.62, 0.92])}% 0 0)`;
        top.toggleAttribute('data-opening', progress < 1);
    });
};
