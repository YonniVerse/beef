import { advance, between, find, followPin, moveThrough, settleIn, type Scene } from './scroll';

const WAIT_IN_SECONDS = 23 * 60;

function formatClock(seconds: number): string {
    const pad = (value: number) => String(value).padStart(2, '0');
    return `${pad(Math.floor(seconds / 60))}:${pad(seconds % 60)}`;
}

/** Le chrono tourne au restaurant, puis le plan glisse jusqu'à l'endroit où la bande a mangé. */
export const takeaway: Scene = (section) => {
    const plan = find(section, '[data-plan]');
    const shop = find(section, '[data-shop]');
    const spot = find(section, '[data-spot]');
    const clock = find(section, '[data-clock]');
    const waiting = find(section, '[data-waiting]');
    const served = find(section, '[data-served]');
    const phone = find(section, '.takeaway-phone');
    const distanceX = spot.offsetLeft - shop.offsetLeft;
    const distanceY = spot.offsetTop + spot.offsetHeight - (shop.offsetTop + shop.offsetHeight);

    return followPin(section, (progress) => {
        const elapsed = advance(progress, [0.02, 0.36]);
        const travel = moveThrough(progress, [0.4, 0.64]);
        const landing = settleIn(progress, [0.62, 0.72]);
        const isServed = elapsed === 1;
        clock.textContent = formatClock(Math.round(elapsed * WAIT_IN_SECONDS));
        waiting.style.visibility = isServed ? 'hidden' : 'visible';
        served.style.visibility = isServed ? 'visible' : 'hidden';
        plan.style.transform = `translate(${distanceX * (1 - travel)}px, ${distanceY * (1 - travel)}px)`;
        spot.style.opacity = `${advance(progress, [0.62, 0.65])}`;
        spot.style.transform = `translateY(${-60 * (1 - landing)}px) scale(${between(0.9, 1, landing)})`;
        const arrival = settleIn(progress, [0.78, 0.94]);
        phone.style.transform = `translateY(${110 * (1 - arrival)}svh)`;
    });
};
