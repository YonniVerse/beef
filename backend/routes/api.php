<?php

declare(strict_types=1);

use App\Http\Controllers\Api\V1\AuthController;
use App\Http\Controllers\Api\V1\CrewController;
use App\Http\Controllers\Api\V1\GoalController;
use App\Http\Controllers\Api\V1\MealController;
use App\Http\Controllers\Api\V1\MealShareController;
use App\Http\Controllers\Api\V1\MenuItemController;
use App\Http\Controllers\Api\V1\NotificationController;
use App\Http\Controllers\Api\V1\OrderController;
use App\Http\Controllers\Api\V1\OutingController;
use App\Http\Controllers\Api\V1\PhotoController;
use App\Http\Controllers\Api\V1\PlaceController;
use App\Http\Controllers\Api\V1\ProfileController;
use App\Http\Controllers\Api\V1\ProfilePhotoController;
use App\Http\Controllers\Api\V1\SyncController;
use Illuminate\Support\Facades\Route;

Route::post('auth/google', [AuthController::class, 'google'])->middleware('throttle:sign-in');

Route::middleware(['auth:sanctum', 'throttle:account'])->group(function (): void {
    Route::delete('auth/session', [AuthController::class, 'destroy']);

    Route::post('crews', [CrewController::class, 'store'])->middleware('throttle:write');
    Route::get('crews/current', [CrewController::class, 'show']);
    Route::patch('crews/current', [CrewController::class, 'update'])->middleware('throttle:write');
    Route::post('crews/join', [CrewController::class, 'join'])->middleware('throttle:join-crew');
    Route::post('crews/current/invite-code', [CrewController::class, 'renewInviteCode'])->middleware('throttle:write');
    Route::delete('crews/current/membership', [CrewController::class, 'leave']);
    Route::delete('crews/current/members/{member}', [CrewController::class, 'removeMember'])->middleware('throttle:write');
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

    Route::post('orders', [OrderController::class, 'store'])->middleware('throttle:write');
    Route::put('orders/{order}/stop', [OrderController::class, 'stop'])->middleware('throttle:write');
    Route::patch('orders/{order}', [OrderController::class, 'update'])->middleware('throttle:write');
    Route::delete('orders/{order}', [OrderController::class, 'destroy'])->middleware('throttle:write');
    Route::put('meals/{meal}/rating', [MealController::class, 'rate'])->middleware('throttle:write');

    Route::post('meals/{meal}/photos/signature', [PhotoController::class, 'sign'])->middleware('throttle:write');
    Route::post('meals/{meal}/photos', [PhotoController::class, 'store'])->middleware('throttle:write');
    Route::delete('photos/{photo}', [PhotoController::class, 'destroy']);

    Route::middleware('throttle:write')->group(function (): void {
        Route::put('places/{place}/favorite', [PlaceController::class, 'addFavorite']);
        Route::delete('places/{place}/favorite', [PlaceController::class, 'removeFavorite']);
        Route::patch('meals/{meal}', [MealController::class, 'update']);
        Route::delete('meals/{meal}', [MealController::class, 'destroy']);
        Route::put('meals/{meal}/dishes', [MealShareController::class, 'update']);
        Route::put('meals/{meal}/participation', [MealShareController::class, 'join']);
        Route::delete('meals/{meal}/participation', [MealShareController::class, 'leave']);
        Route::post('outings', [OutingController::class, 'store']);
        Route::patch('outings/{outing}', [OutingController::class, 'update']);
        Route::delete('outings/{outing}', [OutingController::class, 'destroy']);
        Route::put('outings/{outing}/answer', [OutingController::class, 'answer']);
        Route::put('outings/{outing}/meal', [OutingController::class, 'linkMeal']);

        Route::post('goals', [GoalController::class, 'store']);
        Route::patch('goals/{goal}', [GoalController::class, 'update']);
        Route::delete('goals/{goal}', [GoalController::class, 'destroy']);

        Route::put('notifications/read', [NotificationController::class, 'readAll']);
        Route::put('notifications/{notification}/read', [NotificationController::class, 'read']);
        Route::put('devices/current', [NotificationController::class, 'registerDevice']);
        Route::patch('profile', [ProfileController::class, 'update']);
        Route::delete('profile', [ProfileController::class, 'destroy']);
        Route::post('profile/photo/signature', [ProfilePhotoController::class, 'sign']);
        Route::put('profile/photo', [ProfilePhotoController::class, 'update']);
        Route::delete('profile/photo', [ProfilePhotoController::class, 'destroy']);
        Route::put('profile/notifications', [ProfileController::class, 'switchTopic']);
        Route::put('profile/tastes', [ProfileController::class, 'replaceTastes']);
    });

    Route::get('profile', [ProfileController::class, 'show']);
    Route::get('sync', SyncController::class);
});
