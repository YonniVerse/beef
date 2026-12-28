<?php

declare(strict_types=1);

use App\Http\Controllers\AdminAccountController;
use App\Http\Controllers\AdminAuthController;
use App\Http\Controllers\AdminCardController;
use App\Http\Controllers\AdminController;
use App\Http\Controllers\AdminPlaceController;
use App\Http\Middleware\AdminAccess;
use App\Http\Middleware\AdminSecurityHeaders;
use App\Http\Middleware\HandleInertiaRequests;
use Illuminate\Support\Facades\Route;

Route::middleware([HandleInertiaRequests::class, AdminSecurityHeaders::class])->group(function (): void {
    Route::get('/admin/login', [AdminAuthController::class, 'showLogin'])->name('admin.login');
    Route::post('/admin/login', [AdminAuthController::class, 'login'])->middleware('throttle:admin-login')->name('admin.login.store');
    Route::post('/admin/logout', [AdminAuthController::class, 'logout'])->name('admin.logout');

    Route::middleware(AdminAccess::class)->prefix('admin')->group(function (): void {
        Route::get('/', [AdminController::class, 'dashboard'])->name('admin.dashboard');
        Route::get('/cards', [AdminCardController::class, 'index'])->name('admin.cards');
        Route::get('/{page}', [AdminController::class, 'page'])->name('admin.page');
        Route::post('/cards/preview', [AdminCardController::class, 'preview'])->name('admin.cards.preview');
        Route::post('/cards/import', [AdminCardController::class, 'import'])->name('admin.cards.import');
        Route::patch('/places/{place}', [AdminPlaceController::class, 'update'])->name('admin.places.update');
        Route::patch('/menu-items/{menuItem}', [AdminCardController::class, 'updateMenuItem'])->name('admin.menu-items.update');
        Route::delete('/accounts/{user}/devices', [AdminAccountController::class, 'disconnect'])->name('admin.accounts.disconnect');
    });
});
