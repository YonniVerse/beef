import type { ReactNode } from 'react';

const dialogClassName =
    'fixed inset-0 z-20 grid grid-cols-[minmax(0,1fr)] place-items-center overflow-y-auto bg-stone-950/50 p-4';
const dialogPanelClassName = 'my-auto w-full max-w-md rounded-xl bg-white p-6 shadow-xl';
const dialogButtonClassName = [
    'mt-4 min-h-12 text-sm underline focus-visible:outline',
    'focus-visible:outline-2 focus-visible:outline-red-700',
].join(' ');

export function Dialog({ children, open, onClose }: { children: ReactNode; open: boolean; onClose: () => void }) {
    if (!open) return null;
    return (
        <div className={dialogClassName} role="dialog" aria-modal="true">
            <div className={dialogPanelClassName}>
                {children}
                <button className={dialogButtonClassName} onClick={onClose}>
                    Annuler
                </button>
            </div>
        </div>
    );
}
