import type { Contribution } from '../../types';

const fieldLabels: Record<string, string> = {
    name: 'Nom',
    address: 'Adresse',
    type: 'Type',
    aliases: 'Autres noms',
    latitude: 'Latitude',
    longitude: 'Longitude',
    phone: 'Téléphone',
    opening_hours: 'Horaires',
    is_closed: 'Fermé',
    is_verified: 'Vérifié',
    is_hidden: 'Masqué',
    is_pending: 'En attente',
    photo_credit: 'Crédit photo',
    category: 'Catégorie',
    sizes: 'Tailles et prix',
    ingredients: 'Ingrédients',
    section: 'Section',
    tags: 'Étiquettes',
    note: 'Remarque',
    is_retired: 'Retiré',
    price_changed_at: 'Prix modifié le',
    added: 'Ajoutés',
    changed: 'Modifiés',
    retired: 'Retirés',
    values: 'Valeurs',
    id: 'Identifiant',
};

const hiddenFields = ['position', 'is_counted', 'is_from_community'];

const kindLabels: Record<string, string> = {
    create: 'Création',
    update: 'Modification',
    import: 'Import de carte',
};

export function ContributionSubject({ contribution }: { contribution: Contribution }) {
    return (
        <div className="min-w-0">
            <p className="break-words font-semibold">{contribution.subjectName}</p>
            <p className="mt-1 break-words text-xs text-stone-600">
                {contribution.subjectType === 'place' ? 'Lieu' : 'Plat'} ·{' '}
                {kindLabels[contribution.kind] ?? contribution.kind}
                {contribution.menuItem?.placeName ? ` · ${contribution.menuItem.placeName}` : ''}
            </p>
            {contribution.cancelledAt && (
                <p className="mt-1 text-xs text-red-700">Annulée le {formatDate(contribution.cancelledAt)}</p>
            )}
            <div className="mt-1 flex flex-wrap gap-1 text-xs">
                {contribution.place?.isPending && <Tag>En attente</Tag>}
                {contribution.place?.isHidden && <Tag>Masqué</Tag>}
                {contribution.place?.isVerified && <Tag>Vérifié</Tag>}
                {contribution.menuItem?.isRetired && <Tag>Retiré</Tag>}
                {contribution.author?.isBlocked && <Tag>Ajouts bloqués</Tag>}
            </div>
        </div>
    );
}

function Tag({ children }: { children: string }) {
    return <span className="rounded bg-stone-100 px-1.5 py-0.5 text-stone-700">{children}</span>;
}

export function ContributionChanges({ contribution }: { contribution: Contribution }) {
    return (
        <div className="grid min-w-0 gap-2 text-sm">
            {contribution.before && contribution.kind === 'update' && (
                <ValueBlock label="Avant" value={contribution.before} />
            )}
            {contribution.after && (
                <ValueBlock
                    label={contribution.kind === 'create' ? 'Ajouté' : 'Après'}
                    value={contribution.after}
                    onlyFilled={contribution.kind !== 'update'}
                />
            )}
            {!contribution.before && !contribution.after && <span className="text-stone-600">Aucune valeur</span>}
        </div>
    );
}

type ValueBlockProps = { label: string; value: Record<string, unknown>; onlyFilled?: boolean };

function ValueBlock({ label, value, onlyFilled = false }: ValueBlockProps) {
    const entries = Object.entries(value).filter(
        ([key, entry]) => !hiddenFields.includes(key) && (!onlyFilled || isFilled(entry)),
    );
    return (
        <div className="min-w-0">
            <p className="text-xs font-semibold uppercase tracking-wide text-stone-500">{label}</p>
            {entries.length === 0 ? (
                <p className="text-stone-600">Aucune valeur</p>
            ) : (
                <ul className="mt-1 grid gap-1">
                    {entries.map(([key, entry]) => (
                        <li key={key} className="min-w-0 break-words">
                            <span className="font-medium">{fieldLabels[key] ?? key} : </span>
                            <span className="whitespace-pre-wrap break-words">{formatValue(entry)}</span>
                        </li>
                    ))}
                </ul>
            )}
        </div>
    );
}

function formatValue(value: unknown): string {
    if (value === null || value === undefined || value === '') return 'Vide';
    if (typeof value === 'boolean') return value ? 'Oui' : 'Non';
    if (Array.isArray(value)) return value.length === 0 ? 'Aucun' : value.map(formatEntry).join(', ');
    if (typeof value === 'number') return String(Math.round(value * 1e6) / 1e6);
    return typeof value === 'object' ? JSON.stringify(value) : String(value);
}

function formatEntry(entry: unknown): string {
    if (typeof entry !== 'object' || entry === null) return formatValue(entry);
    const { label, price, name } = entry as { label?: string | null; price?: number | null; name?: string };
    if (name) return name;
    if (price === undefined) return JSON.stringify(entry);
    const amount = price === null ? 'sans prix' : `${price.toLocaleString('fr-FR')} Ar`;
    return label ? `${label} : ${amount}` : amount;
}

function isFilled(value: unknown): boolean {
    return value !== null && value !== false && value !== '' && !(Array.isArray(value) && value.length === 0);
}

export function formatDate(value: string): string {
    const date = new Date(value);
    if (Number.isNaN(date.getTime())) return value;
    return new Intl.DateTimeFormat('fr-FR', { dateStyle: 'medium', timeStyle: 'short' }).format(date);
}
