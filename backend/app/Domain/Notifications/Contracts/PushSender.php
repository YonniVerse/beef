<?php

declare(strict_types=1);

namespace App\Domain\Notifications\Contracts;

use App\Domain\Notifications\Data\PushMessage;

interface PushSender
{
    /**
     * Ne lève pas d'exception : un envoi raté se rattrape à la prochaine synchronisation.
     *
     * @param  list<PushMessage>  $messages
     * @return list<string> installations que le service ne connaît plus
     */
    public function send(array $messages): array;
}
