<?php

declare(strict_types=1);

namespace App\Domain\Notifications\Actions;

use App\Domain\Crews\Models\CrewMember;
use App\Domain\Notifications\Data\CrewEvent;
use App\Domain\Notifications\Enums\NotificationType;
use App\Domain\Notifications\Models\Notification;
use Illuminate\Database\Eloquent\Builder;
use Illuminate\Support\Facades\DB;

use function Illuminate\Support\defer;

/** À appeler dans la transaction de l'événement : l'un n'existe jamais sans l'autre. */
final class NotifyMembers
{
    public function __construct(private readonly PushNotifications $pushNotifications) {}

    /** @param list<string>|null $amongIds limite les destinataires, sinon toute la bande */
    public function handle(CrewEvent $event, ?array $amongIds = null): void
    {
        $created = [];

        foreach ($this->recipientIds($event, $amongIds) as $userId) {
            if (! $this->joinsUnreadPhotos($event, $userId)) {
                $created[] = Notification::create([
                    'user_id' => $userId, 'crew_id' => $event->crewId, 'actor_id' => $event->actorId,
                    'type' => $event->type, 'subject_id' => $event->subjectId, 'occurred_at' => now(),
                ]);
            }
        }

        if ($created !== []) {
            // Une transaction annulée puis rejouée ne doit rien envoyer, et l'envoi ne retarde pas la réponse.
            DB::afterCommit(fn () => defer(fn () => $this->pushNotifications->handle($created)));
        }
    }

    /**
     * @param  list<string>|null  $amongIds
     * @return list<string>
     */
    private function recipientIds(CrewEvent $event, ?array $amongIds): array
    {
        $muted = DB::table('notification_mutes')->where('topic', $event->type->topic()->value)->select('user_id');

        /** @var list<string> */
        return CrewMember::where('crew_id', $event->crewId)->whereNotIn('user_id', $muted)
            ->when($event->actorId, fn (Builder $query, string $actorId) => $query->where('user_id', '!=', $actorId))
            ->when($amongIds !== null, fn (Builder $query) => $query->whereIn('user_id', $amongIds ?? []))
            ->orderBy('user_id')->pluck('user_id')->all();
    }

    /** Plusieurs photos d'un même repas font une seule notification tant qu'elle n'est pas lue. */
    private function joinsUnreadPhotos(CrewEvent $event, string $userId): bool
    {
        if ($event->type !== NotificationType::PhotosAdded) {
            return false;
        }

        $unread = Notification::where('user_id', $userId)->where('type', $event->type)
            ->where('subject_id', $event->subjectId)->whereNull('read_at')->first();

        return $unread !== null && $unread->update([
            'occurred_at' => now(),
            'actor_id' => $unread->actor_id === $event->actorId ? $event->actorId : null,
        ]);
    }
}
