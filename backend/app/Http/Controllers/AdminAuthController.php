<?php

declare(strict_types=1);

namespace App\Http\Controllers;

use App\Domain\Accounts\Contracts\GoogleTokenVerifier;
use App\Domain\Accounts\Models\User;
use Illuminate\Http\RedirectResponse;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\Auth;
use Illuminate\Validation\ValidationException;
use Inertia\Inertia;
use Inertia\Response;

final class AdminAuthController extends Controller
{
    public function showLogin(Request $request): Response|RedirectResponse
    {
        return $request->user('web') === null
            ? Inertia::render('AdminLogin', ['googleClientId' => config('services.google.client_id')])
            : to_route('admin.dashboard');
    }

    public function login(Request $request, GoogleTokenVerifier $verifier): RedirectResponse
    {
        $token = $request->string('idToken')->toString();
        abort_if($token === '', 422, 'Jeton Google manquant.');
        $identity = $verifier->verify($token);
        abort_unless($identity->isEmailVerified, 403);
        $emails = config('admin.emails', []);
        if (! is_array($emails) || ! in_array(strtolower($identity->email), $emails, true)) {
            throw ValidationException::withMessages(['idToken' => 'Cette adresse n’est pas autorisée.']);
        }

        $user = User::query()->where('google_id', $identity->googleId)->first();
        abort_if($user === null, 403, 'Ce compte Beef doit être créé dans l’application.');

        Auth::guard('web')->login($user);
        $request->session()->regenerate();

        return to_route('admin.dashboard');
    }

    public function logout(Request $request): RedirectResponse
    {
        Auth::guard('web')->logout();
        $request->session()->invalidate();
        $request->session()->regenerateToken();

        return to_route('admin.login');
    }
}
