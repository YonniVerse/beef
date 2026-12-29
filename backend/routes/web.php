<?php

declare(strict_types=1);

use App\Http\Controllers\AdminAccountController;
use App\Http\Controllers\AdminAuthController;
use App\Http\Controllers\AdminCardController;
use App\Http\Controllers\AdminCommunityController;
use App\Http\Controllers\AdminController;
use App\Http\Controllers\AdminPlaceController;
use App\Http\Middleware\AdminAccess;
use App\Http\Middleware\AdminSecurityHeaders;
use App\Http\Middleware\HandleInertiaRequests;
use App\Http\Middleware\ThrottleAdminVisits;
use Illuminate\Support\Facades\Route;

Route::middleware([HandleInertiaRequests::class, AdminSecurityHeaders::class, ThrottleAdminVisits::class.':admin'])->group(function (): void {
    Route::get('/admin/login', [AdminAuthController::class, 'showLogin'])->name('admin.login');
    Route::post('/admin/login', [AdminAuthController::class, 'login'])->middleware('throttle:admin-login')->name('admin.login.store');
    Route::post('/admin/logout', [AdminAuthController::class, 'logout'])->name('admin.logout');

    Route::middleware(AdminAccess::class)->prefix('admin')->group(function (): void {
        Route::get('/', [AdminController::class, 'dashboard'])->name('admin.dashboard');
        Route::get('/cards', [AdminCardController::class, 'index'])->name('admin.cards');
        Route::get('/community', [AdminController::class, 'page'])->defaults('page', 'community')->name('admin.community');
        Route::get('/{page}', [AdminController::class, 'page'])->name('admin.page');
        Route::post('/community/places/{place}/accept', [AdminCommunityController::class, 'accept'])->whereUuid('place')->name('admin.community.accept');
        Route::post('/community/places/{place}/hide', [AdminCommunityController::class, 'hide'])->whereUuid('place')->name('admin.community.hide');
        Route::post('/community/places/{place}/show', [AdminCommunityController::class, 'show'])->whereUuid('place')->name('admin.community.show');
        Route::post('/community/places/{place}/verify', [AdminCommunityController::class, 'verify'])->whereUuid('place')->name('admin.community.verify');
        Route::post('/community/contributions/{contribution}/cancel', [AdminCommunityController::class, 'cancel'])->whereUuid('contribution')->name('admin.community.cancel');
        Route::post('/community/accounts/{user}/block', [AdminCommunityController::class, 'block'])->whereUuid('user')->name('admin.community.block');
        Route::post('/community/accounts/{user}/unblock', [AdminCommunityController::class, 'unblock'])->whereUuid('user')->name('admin.community.unblock');
        Route::post('/cards/preview', [AdminCardController::class, 'preview'])->name('admin.cards.preview');
        Route::post('/cards/import', [AdminCardController::class, 'import'])->name('admin.cards.import');
        Route::patch('/places/{place}', [AdminPlaceController::class, 'update'])->whereUuid('place')->name('admin.places.update');
        Route::patch('/menu-items/{menuItem}', [AdminCardController::class, 'updateMenuItem'])->whereUuid('menuItem')->name('admin.menu-items.update');
        Route::delete('/accounts/{user}/devices', [AdminAccountController::class, 'disconnect'])->whereUuid('user')->name('admin.accounts.disconnect');
    });
});
