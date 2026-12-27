<?php

declare(strict_types=1);

namespace App\Domain\Accounts\Actions;

use App\Domain\Accounts\Contracts\GoogleTokenVerifier;
use App\Domain\Accounts\Models\User;

final class SignInWithGoogle
{
    public function __construct(private readonly GoogleTokenVerifier $verifier) {}

    public function handle(string $idToken): User
    {
        $identity = $this->verifier->verify($idToken);
        $profile = ['name' => $identity->name, 'email' => $identity->email, 'avatar_url' => $identity->avatarUrl];

        // createOrFirst s'appuie sur l'unicité en base : deux premières connexions simultanées ne font qu'un compte.
        $user = User::createOrFirst(['google_id' => $identity->googleId], $profile);

        if (! $user->wasRecentlyCreated) {
            $user->update($profile);
        }

        return $user;
    }
}
