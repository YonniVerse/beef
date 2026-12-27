<?php

declare(strict_types=1);

namespace App\Domain\Photos\Actions;

use App\Domain\Photos\Contracts\PhotoStorage;
use App\Domain\Photos\Models\Photo;
use Illuminate\Database\Eloquent\Collection;
use Illuminate\Support\Facades\DB;

final class ErasePhotos
{
    public function __construct(private readonly PhotoStorage $storage) {}

    /** @param Collection<int, Photo> $photos */
    public function handle(Collection $photos): void
    {
        // Les fichiers d'abord : en cas d'échec les photos restent, et la personne peut réessayer.
        $this->storage->delete(array_values($photos->map(fn (Photo $photo): string => $photo->public_id)->all()));

        DB::transaction(function () use ($photos): void {
            $crewIds = DB::table('meals')->whereIn('id', $photos->pluck('meal_id'))->pluck('crew_id', 'id');
            DB::table('photo_deletions')->insertOrIgnore(array_values($photos->map(fn (Photo $photo): array => [
                'photo_id' => $photo->id, 'public_id' => $photo->public_id, 'crew_id' => $crewIds[$photo->meal_id],
            ])->all()));
            Photo::whereKey($photos->modelKeys())->delete();
        });
    }
}
