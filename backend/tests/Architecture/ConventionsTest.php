<?php

declare(strict_types=1);

arch('strict types everywhere')->expect('App')->toUseStrictTypes();

arch('no debug calls')->expect(['dd', 'dump', 'ddd', 'var_dump', 'print_r', 'ray'])->not->toBeUsed();

arch('the domain does not know HTTP')->expect('App\Domain')->not->toUse(['App\Http', 'Illuminate\Http']);
