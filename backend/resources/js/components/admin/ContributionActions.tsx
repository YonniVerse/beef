import type { Contribution } from '../../types';
import { Button } from '../ui/Button';

const quiet = 'border border-stone-300 !bg-white !text-stone-900 hover:!bg-stone-100';

export function ContributionActions({
    contribution,
    busy,
    act,
    ask,
}: {
    contribution: Contribution;
    busy: boolean;
    act: (url: string) => void;
    ask: (action: 'hide' | 'block', contribution: Contribution) => void;
}) {
    const place = contribution.place;
    const author = contribution.author;
    return (
        <div className="flex flex-wrap gap-2">
            {place?.isPending && (
                <Button type="button" disabled={busy} onClick={() => act(`/admin/community/places/${place.id}/accept`)}>
                    Accepter
                </Button>
            )}
            {!contribution.cancelledAt && (
                <Button
                    type="button"
                    className={quiet}
                    disabled={busy}
                    onClick={() => act(`/admin/community/contributions/${contribution.id}/cancel`)}
                >
                    Annuler ce changement
                </Button>
            )}
            {place &&
                (place.isHidden ? (
                    <Button
                        type="button"
                        className={quiet}
                        disabled={busy}
                        onClick={() => act(`/admin/community/places/${place.id}/show`)}
                    >
                        Remontrer
                    </Button>
                ) : (
                    <Button type="button" className={quiet} disabled={busy} onClick={() => ask('hide', contribution)}>
                        Masquer
                    </Button>
                ))}
            {place && !place.isVerified && (
                <Button
                    type="button"
                    className={quiet}
                    disabled={busy}
                    onClick={() => act(`/admin/community/places/${place.id}/verify`)}
                >
                    Marquer vérifié
                </Button>
            )}
            {author &&
                (author.isBlocked ? (
                    <Button
                        type="button"
                        className={quiet}
                        disabled={busy}
                        onClick={() => act(`/admin/community/accounts/${author.id}/unblock`)}
                    >
                        Débloquer
                    </Button>
                ) : (
                    <Button type="button" className={quiet} disabled={busy} onClick={() => ask('block', contribution)}>
                        Bloquer les ajouts
                    </Button>
                ))}
        </div>
    );
}
