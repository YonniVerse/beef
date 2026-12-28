<?php

declare(strict_types=1);

namespace App\Http\Controllers;

use App\Domain\Places\Actions\UpdatePlace;
use App\Http\Requests\UpdatePlaceRequest;
use Illuminate\Http\RedirectResponse;

final class AdminPlaceController extends Controller
{
    public function update(UpdatePlaceRequest $request, string $place, UpdatePlace $update): RedirectResponse
    {
        $update->handle($place, $request->validated());

        return back()->with('success', 'Lieu modifié.');
    }
}
