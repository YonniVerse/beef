<?php

declare(strict_types=1);

namespace App\Console\Commands;

use App\Console\Demo\FillDemoGroup;
use App\Domain\Shared\Exceptions\DomainError;
use Illuminate\Console\Command;

final class DemoCommand extends Command
{
    protected $signature = 'beef:demo';

    protected $description = 'Fill the local database with a made-up group and print how to open the app as Ana';

    public function handle(FillDemoGroup $fillDemoGroup): int
    {
        // This command gives a session without Google: it must never work on the online server.
        if (! $this->laravel->environment('local')) {
            $this->error('beef:demo only runs in the local environment.');

            return self::FAILURE;
        }

        try {
            $ana = $fillDemoGroup->handle();
        } catch (DomainError $exception) {
            $this->error('The demo group could not be filled: '.$exception::CODE.'.');

            return self::FAILURE;
        }

        $token = $ana->createToken('android')->plainTextToken;
        $this->info('The demo group is ready. With the debug app installed, open it as Ana:');
        $this->line('adb shell "am start --activity-clear-task -n mg.beef.app/.DebugStartActivity'
            ." --es userId {$ana->id} --es token '{$token}'\"");

        return self::SUCCESS;
    }
}
