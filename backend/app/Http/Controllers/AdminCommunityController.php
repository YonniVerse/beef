<?php

declare(strict_types=1);

namespace App\Http\Controllers;

use App\Domain\Accounts\Models\User;
use App\Domain\Community\Actions\CancelContribution;
use App\Domain\Community\Actions\SetAddingBlocked;
use App\Domain\Places\Actions\UpdatePlace;
use Illuminate\Http\RedirectResponse;
use Illuminate\Http\Request;

final class AdminCommunityController extends Controller
{
    public function accept(Request $request, string $place, UpdatePlace $update): RedirectResponse
    {
        return $this->moderate($request, $place, ['is_pending' => false], $update, 'Lieu accepté.');
    }

    public function hide(Request $request, string $place, UpdatePlace $update): RedirectResponse
    {
        return $this->moderate($request, $place, ['is_hidden' => true], $update, 'Lieu masqué.');
    }

    public function show(Request $request, string $place, UpdatePlace $update): RedirectResponse
    {
        return $this->moderate($request, $place, ['is_hidden' => false], $update, 'Lieu remontré.');
    }

    public function verify(Request $request, string $place, UpdatePlace $update): RedirectResponse
    {
        return $this->moderate($request, $place, ['is_verified' => true], $update, 'Lieu marqué vérifié.');
    }

    public function cancel(string $contribution, CancelContribution $cancel): RedirectResponse
    {
        $cancel->handle($contribution);

        return back()->with('success', 'Contribution annulée.');
    }

    public function block(Request $request, string $user, SetAddingBlocked $set): RedirectResponse
    {
        return $this->setBlocked($request, $user, true, $set, 'Ajouts bloqués.');
    }

    public function unblock(Request $request, string $user, SetAddingBlocked $set): RedirectResponse
    {
        return $this->setBlocked($request, $user, false, $set, 'Ajouts débloqués.');
    }

    /** @param array<string, bool> $changes */
    private function moderate(
        Request $request,
        string $place,
        array $changes,
        UpdatePlace $update,
        string $message,
    ): RedirectResponse {
        $update->handleAsAdmin($place, $changes, $this->admin($request));

        return back()->with('success', $message);
    }

    private function setBlocked(
        Request $request,
        string $userId,
        bool $isBlocked,
        SetAddingBlocked $set,
        string $message,
    ): RedirectResponse {
        $set->handle(User::query()->findOrFail($userId), $isBlocked);

        return back()->with('success', $message);
    }

    private function admin(Request $request): ?User
    {
        $admin = $request->user('web');

        return $admin instanceof User ? $admin : null;
    }
}
