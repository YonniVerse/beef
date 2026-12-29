<?php

declare(strict_types=1);

namespace App\Domain\Tastes\Actions;

use App\Domain\Accounts\Models\User;
use Illuminate\Auth\AuthenticationException;
use Illuminate\Support\Facades\DB;

final class ReplaceTastes
{
    /** @param list<array{family: string, answer: string}> $answers toutes les réponses : une famille absente s'efface */
    public function handle(User $user, array $answers): void
    {
        DB::transaction(function () use ($user, $answers): void {
            // Deux envois passent l'un après l'autre, et le compte a pu être supprimé depuis l'authentification.
            User::whereNull('deleted_at')->lockForUpdate()->find($user->id) ?? throw new AuthenticationException;

            DB::table('taste_answers')->where('user_id', $user->id)->delete();
            DB::table('taste_answers')->insert(array_map(
                fn (array $given): array => ['user_id' => $user->id, 'family' => $given['family'], 'answer' => $given['answer']],
                $answers,
            ));
        });
    }
}
