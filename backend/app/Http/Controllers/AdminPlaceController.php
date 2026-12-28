<?php

declare(strict_types=1);

namespace App\Http\Controllers;

use App\Domain\Photos\Exceptions\PhotoStorageUnavailable;
use App\Domain\Places\Actions\UpdatePlace;
use App\Domain\Places\Actions\UpdatePlacePhoto;
use App\Http\Requests\AdminUpdatePlaceRequest;
use Illuminate\Http\RedirectResponse;

final class AdminPlaceController extends Controller
{
    public function update(
        AdminUpdatePlaceRequest $request,
        string $place,
        UpdatePlace $update,
        UpdatePlacePhoto $updatePhoto,
    ): RedirectResponse {
        $update->handle($place, $request->changes());
        if (($photo = $request->photoChange()) !== null) {
            try {
                $updatePhoto->handle($place, $photo);
            } catch (PhotoStorageUnavailable) {
                return back()->withErrors(['photo' => __('errors.place_photo_not_saved')]);
            }
        }

        return back()->with('success', 'Lieu modifié.');
    }
}
