<?php

declare(strict_types=1);

namespace App\Domain\Accounts\Actions;

use App\Domain\Accounts\Contracts\GoogleTokenVerifier;
use App\Domain\Accounts\Models\AccountDeletion;
use App\Domain\Accounts\Models\User;

final class SignInWithGoogle
{
    public function __construct(
        private readonly GoogleTokenVerifier $verifier,
        private readonly HashGoogleId $hashGoogleId,
    ) {}

    public function handle(string $idToken): User
    {
        $identity = $this->verifier->verify($idToken);
        $profile = ['email' => $identity->email, 'avatar_url' => $identity->avatarUrl];
        $fingerprint = $this->hashGoogleId->handle($identity->googleId);
        $deletion = AccountDeletion::find($fingerprint);

        // createOrFirst s'appuie sur l'unicité en base : deux premières connexions simultanées ne font qu'un compte.
        $user = User::createOrFirst(['google_id' => $identity->googleId], [
            'name' => $identity->name, ...$profile, 'is_adding_blocked' => $deletion->is_adding_blocked ?? false,
        ]);

        // Le nom de Google ne sert qu'à la création : la personne peut le changer dans l'application.
        if (! $user->wasRecentlyCreated) {
            $user->update($profile);
        }

        return $user;
    }
}
