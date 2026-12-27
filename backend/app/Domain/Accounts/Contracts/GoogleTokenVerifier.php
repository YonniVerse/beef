<?php

declare(strict_types=1);

namespace App\Domain\Accounts\Contracts;

use App\Domain\Accounts\Data\GoogleIdentity;
use App\Domain\Accounts\Exceptions\GoogleUnavailable;
use App\Domain\Accounts\Exceptions\InvalidGoogleToken;

interface GoogleTokenVerifier
{
    /**
     * @throws InvalidGoogleToken
     * @throws GoogleUnavailable
     */
    public function verify(string $idToken): GoogleIdentity;
}
