import Lenis from 'lenis';
import { choose } from './choose';
import { hero } from './hero';
import { memories } from './memories';
import { menu } from './menu';
import { reveal } from './reveal';
import type { Scene, Stop } from './scroll';
import { takeaway } from './takeaway';

const scenes: Record<string, Scene> = { hero, menu, reveal, takeaway, choose, memories };

const LONGEST_WAIT_MS = 600;

/** Laisse le navigateur répondre entre deux scènes. Safari ne connaît pas requestIdleCallback. */
function whenIdle(task: () => void): void {
    if ('requestIdleCallback' in window) requestIdleCallback(task, { timeout: LONGEST_WAIT_MS });
    else setTimeout(task, 0);
}

function startScenes(): Stop {
    const waiting = Object.entries(scenes);
    const stops: Stop[] = [];
    let isStopped = false;

    const startNext = () => {
        const next = waiting.shift();
        if (!next || isStopped) return;
        const [name, scene] = next;
        const section = document.querySelector<HTMLElement>(`[data-scene="${name}"]`);
        if (section) stops.push(scene(section));
        whenIdle(startNext);
    };

    startNext();
    return () => {
        isStopped = true;
        stops.forEach((stop) => stop());
    };
}

/** Les scènes mesurent la page : elles repartent quand sa largeur change, pas quand la barre du navigateur se replie. */
function restartOnResize(stop: Stop): void {
    let width = innerWidth;
    let current = stop;
    addEventListener('resize', () => {
        if (innerWidth === width) return;
        width = innerWidth;
        current();
        current = startScenes();
    });
}

if (document.documentElement.classList.contains('animated')) {
    new Lenis({ autoRaf: true, anchors: true });
    restartOnResize(startScenes());
}

// Le réglage peut changer pendant la visite : la page repart alors dans le bon mode.
matchMedia('(prefers-reduced-motion: reduce)').addEventListener('change', () => location.reload());
