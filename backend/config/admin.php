<?php

declare(strict_types=1);

return [
    'max_import_bytes' => 2_000_000,
    'emails' => array_values(array_filter(array_map(
        static fn (string $email): string => strtolower(trim($email)),
        explode(',', (string) env('ADMIN_EMAILS', '')),
    ))),
];
