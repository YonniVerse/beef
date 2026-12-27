<?php

declare(strict_types=1);

use App\Http\Controllers\Api\V1\AuthController;
use App\Http\Controllers\Api\V1\CrewController;
use App\Http\Controllers\Api\V1\MealController;
use App\Http\Controllers\Api\V1\MenuItemController;
use App\Http\Controllers\Api\V1\PhotoController;
use App\Http\Controllers\Api\V1\PlaceController;
use App\Http\Controllers\Api\V1\SyncController;
use Illuminate\Support\Facades\Route;

Route::post('auth/google', [AuthController::class, 'google'])->middleware('throttle:sign-in');

Route::middleware(['auth:sanctum', 'throttle:account'])->group(function (): void {
    Route::delete('auth/session', [AuthController::class, 'destroy']);

    Route::post('crews', [CrewController::class, 'store'])->middleware('throttle:write');
    Route::get('crews/current', [CrewController::class, 'show']);
    Route::post('crews/join', [CrewController::class, 'join'])->middleware('throttle:join-crew');
    Route::post('crews/current/invite-code', [CrewController::class, 'renewInviteCode'])->middleware('throttle:write');
    Route::delete('crews/current/membership', [CrewController::class, 'leave']);
    Route::get('crews/current/progress', [CrewController::class, 'progress']);
    Route::get('crews/current/photos', [PhotoController::class, 'index']);

    Route::get('places', [PlaceController::class, 'index']);
    Route::post('places', [PlaceController::class, 'store'])->middleware('throttle:write');
    Route::patch('places/{place}', [PlaceController::class, 'update'])->middleware('throttle:write');
    Route::post('places/{place}/menu-items', [MenuItemController::class, 'store'])->middleware('throttle:write');
    Route::patch('menu-items/{menuItem}', [MenuItemController::class, 'update'])->middleware('throttle:write');

    Route::get('meals', [MealController::class, 'index']);
    Route::post('meals', [MealController::class, 'store'])->middleware('throttle:write');
    Route::get('meals/{meal}', [MealController::class, 'show']);
    Route::put('meals/{meal}/rating', [MealController::class, 'rate'])->middleware('throttle:write');

    Route::post('meals/{meal}/photos/signature', [PhotoController::class, 'sign'])->middleware('throttle:write');
    Route::post('meals/{meal}/photos', [PhotoController::class, 'store'])->middleware('throttle:write');
    Route::delete('photos/{photo}', [PhotoController::class, 'destroy']);

    Route::get('sync', SyncController::class);
});
