import type { ReactNode } from 'react';

export function Table({ children }: { children: ReactNode }) {
    return (
        <div className="overflow-x-auto rounded-xl border border-stone-200 bg-white">
            <table className="min-w-full text-left text-sm">{children}</table>
        </div>
    );
}
