<?php

declare(strict_types=1);

namespace App\Http\Requests;

use App\Domain\Places\Data\PlacePhotoChange;
use App\Domain\Places\Enums\PlaceType;
use App\Http\Rules\PlacePhoto;
use Illuminate\Http\UploadedFile;
use Illuminate\Validation\Rule;

final class AdminUpdatePlaceRequest extends PlaceRequest
{
    /** @return array<string, list<mixed>> */
    public function rules(): array
    {
        return [
            'name' => ['sometimes', 'required', 'string', 'max:80'],
            'address' => ['sometimes', 'nullable', 'string', 'max:160'],
            'type' => ['sometimes', 'required', Rule::enum(PlaceType::class)],
            ...self::ALIASES_RULES,
            'latitude' => ['required_with:longitude', 'numeric', 'between:-90,90'],
            'longitude' => ['required_with:latitude', 'numeric', 'between:-180,180'],
            'phone' => ['sometimes', 'nullable', 'string', 'max:40'],
            'openingHours' => ['sometimes', 'nullable', 'string', 'max:2000'],
            'isClosed' => ['sometimes', 'boolean'],
            'photo' => ['sometimes', 'nullable', 'file', 'max:3072', new PlacePhoto],
            'photoCredit' => ['sometimes', 'nullable', 'string', 'max:300'],
            'removePhoto' => ['sometimes', 'boolean'],
        ];
    }

    /** @return array<string, mixed> */
    public function changes(): array
    {
        $changes = $this->safe()->except(['photo', 'photoCredit', 'removePhoto', 'openingHours', 'isClosed']);

        if ($this->has('openingHours')) {
            $changes['opening_hours'] = $this->input('openingHours');
        }
        if ($this->has('isClosed')) {
            $changes['is_closed'] = $this->boolean('isClosed');
        }

        return $changes;
    }

    public function photoChange(): ?PlacePhotoChange
    {
        if (! $this->hasFile('photo') && ! $this->boolean('removePhoto') && ! $this->has('photoCredit')) {
            return null;
        }

        /** @var UploadedFile|null $photo */
        $photo = $this->file('photo');
        $mime = $photo?->getMimeType();
        $contents = $photo?->get();

        return new PlacePhotoChange(
            is_string($contents) ? $contents : null,
            $mime === 'image/webp' ? 'webp' : ($photo === null ? null : 'jpg'),
            $this->boolean('removePhoto'),
            $this->input('photoCredit'),
        );
    }
}
