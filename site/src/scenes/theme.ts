type Theme = 'light' | 'dark';

const root = document.documentElement;
const button = document.querySelector<HTMLButtonElement>('[data-theme-button]');
const system = matchMedia('(prefers-color-scheme: dark)');

const other = (theme: Theme): Theme => (theme === 'dark' ? 'light' : 'dark');
const current = (): Theme => (root.dataset['theme'] === 'dark' ? 'dark' : 'light');

function show(theme: Theme): void {
    root.dataset['theme'] = theme;
    const label = button?.dataset[other(theme)];
    if (label) button?.setAttribute('aria-label', label);
}

function readChoice(): string | null {
    try {
        return localStorage.getItem('theme');
    } catch {
        return null;
    }
}

function keepChoice(theme: Theme): void {
    try {
        localStorage.setItem('theme', theme);
    } catch {
        // Mémoire interdite par le navigateur : le choix ne dure que la visite.
    }
}

show(current());
button?.addEventListener('click', () => {
    show(other(current()));
    keepChoice(current());
});
// Tant que personne n'a choisi, la page suit le réglage du téléphone.
system.addEventListener('change', () => {
    if (!readChoice()) show(system.matches ? 'dark' : 'light');
});
