<?php

declare(strict_types=1);

namespace App\Domain\Tastes\Actions;

use Illuminate\Database\Query\Builder;
use Illuminate\Support\Collection;
use Illuminate\Support\Facades\DB;

/** Lu depuis les membres du moment, comme les favoris : un départ retire les goûts de la liste sans rien écrire. */
final class ListTastes
{
    /** @return list<array{userId: string, answers: list<array{family: string, answer: string}>}> ceux du lecteur et de sa bande */
    public function handle(string $readerId, ?string $crewId): array
    {
        $tastes = DB::table('taste_answers')->where('user_id', $readerId)
            ->orWhereIn('user_id', fn (Builder $members) => $members->select('user_id')
                ->from('crew_members')->where('crew_id', $crewId))
            ->orderBy('user_id')->orderBy('family')->get(['user_id', 'family', 'answer']);

        return array_values($tastes->groupBy('user_id')->map(fn (Collection $answers, string $userId): array => [
            'userId' => $userId,
            'answers' => array_values($answers->map(
                fn (object $given): array => ['family' => $given->family, 'answer' => $given->answer],
            )->all()),
        ])->all());
    }
}
