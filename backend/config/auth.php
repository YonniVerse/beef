<?php

declare(strict_types=1);

use App\Domain\Accounts\Models\User;

return [
    'providers' => [
        'users' => ['driver' => 'eloquent', 'model' => User::class],
    ],
];
