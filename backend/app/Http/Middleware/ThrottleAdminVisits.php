<?php

declare(strict_types=1);

namespace App\Http\Middleware;

use Illuminate\Routing\Middleware\ThrottleRequests;

/** Une classe à part, pour passer avant la session : chaque visite refusée en écrirait une en base. */
final class ThrottleAdminVisits extends ThrottleRequests {}
