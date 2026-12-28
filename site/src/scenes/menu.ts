import { advance, find, findAll, followPin, type Scene } from './scroll';

/** Le doigt lit la carte : la liste défile, chaque plat dépassé se coche et sa photo tombe sur la pile. */
export const menu: Scene = (section) => {
    const list = find(section, '[data-list]');
    const after = find(section, '.menu-after');
    const count = find(section, '[data-count]');
    const bar = find(section, '[data-bar]');
    const dishes = findAll(section, '[data-dish]');
    const first = Number(section.dataset['first']);
    const row = Number(section.dataset['row']);
    const screen = find(section, '.phone-screen');
    const stage = find(section, '.stage');
    const visible = Math.min(
        screen.offsetHeight,
        stage.getBoundingClientRect().bottom - screen.getBoundingClientRect().top,
    );
    const height = list.offsetHeight;
    let shown = -1;

    const serve = (tasted: number) => {
        if (tasted === shown) return;
        shown = tasted;
        count.textContent = String(tasted);
        bar.style.transform = `scaleX(${tasted / dishes.length})`;
        after.style.clipPath = `inset(0 0 ${tasted ? (1 - first - row * tasted) * 100 : 100}%)`;
        dishes.forEach((dish, index) => {
            const served = index < tasted;
            dish.toggleAttribute('data-served', served);
            dish.style.transform = served
                ? `translateX(${index * 7}%) rotate(${((index * 37) % 11) - 5}deg)`
                : `translateX(${index * 7 + 60}%) rotate(12deg)`;
        });
    };

    return followPin(section, (progress) => {
        const reading = advance(progress, [0.06, 0.9]);
        const line = (first + row * dishes.length * reading) * height;
        const offset = Math.min(Math.max(line - visible * 0.55, 0), height - visible);
        list.style.transform = `translateY(${-offset}px)`;
        serve(Math.round(reading * dishes.length));
    });
};
