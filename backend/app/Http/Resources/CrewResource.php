<?php

declare(strict_types=1);

namespace App\Http\Resources;

use App\Domain\Crews\Models\Crew;
use App\Domain\Crews\Models\CrewMember;
use Illuminate\Http\Request;
use Illuminate\Http\Resources\Json\JsonResource;
use LogicException;

/** @mixin Crew */
final class CrewResource extends JsonResource
{
    /** @return array<string, mixed> */
    public function toArray(Request $request): array
    {
        $this->resource->load('city', 'members.user');
        if ($this->created_at === null) {
            throw new LogicException('Un groupe doit avoir une date de création.');
        }

        return [
            'id' => $this->id,
            'name' => $this->name,
            'createdAt' => $this->created_at->toIso8601String(),
            'creatorId' => $this->creator_id,
            'city' => $this->city->only('id', 'slug', 'name'),
            'inviteCode' => $this->invite_code,
            'isReady' => $this->resource->isReady(),
            // L'adresse des autres membres ne sort jamais du serveur.
            'members' => $this->members->map(fn (CrewMember $member): array => [
                'id' => $member->user->id,
                'name' => $member->user->name,
                'avatarUrl' => ProfilePhotoUrl::of($member->user),
            ])->all(),
        ];
    }
}
