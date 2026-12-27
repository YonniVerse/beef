<?php

declare(strict_types=1);

use App\Http\Controllers\Api\V1\AuthController;
use App\Http\Controllers\Api\V1\CrewController;
use Illuminate\Support\Facades\Route;

Route::post('auth/google', [AuthController::class, 'google'])->middleware('throttle:sign-in');

Route::middleware('auth:sanctum')->group(function (): void {
    Route::delete('auth/session', [AuthController::class, 'destroy']);

    Route::post('crews', [CrewController::class, 'store']);
    Route::get('crews/current', [CrewController::class, 'show']);
    Route::post('crews/join', [CrewController::class, 'join'])->middleware('throttle:join-crew');
    Route::post('crews/current/invite-code', [CrewController::class, 'renewInviteCode']);
    Route::delete('crews/current/membership', [CrewController::class, 'leave']);
});
