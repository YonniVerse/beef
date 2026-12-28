<?php

declare(strict_types=1);

namespace App\Domain\Places\Actions;

use App\Domain\Places\Contracts\PlacePhotoStorage;
use App\Domain\Places\Data\PlacePhotoChange;
use App\Domain\Places\Models\Place;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Log;
use Illuminate\Support\Str;
use Throwable;

final class UpdatePlacePhoto
{
    public function __construct(
        private readonly FindPlace $findPlace,
        private readonly PlacePhotoStorage $storage,
    ) {}

    public function handle(string $placeId, PlacePhotoChange $change): Place
    {
        if ($change->contents === null && ! $change->remove) {
            return $this->save($placeId, ['photo_credit' => $change->credit])[0];
        }

        if ($change->remove) {
            [$place, $oldPublicId] = $this->save($placeId, $this->emptyPhoto());
            $this->deleteOldPhoto($placeId, $oldPublicId);

            return $place;
        }

        $contents = $change->contents;
        $this->findPlace->handle($placeId);
        $newPublicId = 'beef/places/'.Str::random(32);
        $uploaded = $this->storage->upload($newPublicId, $contents, $change->format ?? 'jpg');

        try {
            [$place, $oldPublicId] = $this->save($placeId, [
                'photo_public_id' => $uploaded['publicId'],
                'photo_version' => $uploaded['version'],
                'photo_format' => $uploaded['format'],
                'photo_credit' => $change->credit,
            ]);
        } catch (Throwable $exception) {
            $this->deleteFailedUpload($placeId, $uploaded['publicId']);
            throw $exception;
        }

        $this->deleteOldPhoto($placeId, $oldPublicId);

        return $place;
    }

    /** @return array<string, null> */
    private function emptyPhoto(): array
    {
        return ['photo_public_id' => null, 'photo_version' => null, 'photo_format' => null, 'photo_credit' => null];
    }

    /**
     * @param  array<string, mixed>  $changes
     * @return array{0: Place, 1: string|null}
     */
    private function save(string $placeId, array $changes): array
    {
        return DB::transaction(function () use ($placeId, $changes): array {
            $place = Place::lockForUpdate()->findOrFail($placeId);
            $oldPublicId = $place->photo_public_id;
            $place->fill($changes);
            $place->save();

            return [$place, $oldPublicId];
        });
    }

    private function deleteOldPhoto(string $placeId, ?string $publicId): void
    {
        if ($publicId === null) {
            return;
        }

        try {
            $this->storage->deletePlacePhoto($publicId);
        } catch (Throwable) {
            Log::warning('Photo de lieu à supprimer ultérieurement.', ['place_id' => $placeId]);
        }
    }

    private function deleteFailedUpload(string $placeId, string $publicId): void
    {
        try {
            $this->storage->deletePlacePhoto($publicId);
        } catch (Throwable) {
            Log::warning('Photo de lieu temporaire non supprimée.', ['place_id' => $placeId]);
        }
    }
}
