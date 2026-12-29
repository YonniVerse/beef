<?php

declare(strict_types=1);

namespace App\Http\Controllers;

use App\Domain\Accounts\Models\User;
use App\Domain\Menu\Actions\ImportMenu;
use App\Domain\Menu\Actions\PlanMenuImport;
use App\Domain\Menu\Actions\UpdateMenuItem;
use App\Domain\Menu\Data\MenuCard;
use App\Domain\Menu\Models\MenuItem;
use App\Domain\Places\Models\Place;
use App\Http\Requests\UpdateMenuItemRequest;
use Illuminate\Http\RedirectResponse;
use Illuminate\Http\Request;
use Illuminate\Support\Str;
use Inertia\Inertia;
use Inertia\Response;
use JsonException;

final class AdminCardController extends Controller
{
    public function index(Request $request): Response
    {
        return Inertia::render('Cards', $this->cardsOf($this->placeId($request)));
    }

    public function preview(Request $request, PlanMenuImport $plan): Response
    {
        $payload = $this->cardPayload($request);
        $placeId = $this->placeId($request, true);
        $card = MenuCard::fromArray($payload);
        $changes = $plan->handle($placeId, $card);

        return Inertia::render('Cards', [...$this->cardsOf($placeId), 'preview' => [
            'placeName' => $card->placeName,
            'placeId' => $placeId,
            'card' => json_encode($payload, JSON_THROW_ON_ERROR),
            'items' => array_values(array_map(static fn (array $item): array => [
                'name' => $item['name'], 'section' => $item['section'], 'category' => (string) $item['category'],
                'sizes' => $item['sizes'], 'isCounted' => $item['is_counted'],
            ], $card->dishes)),
            'changes' => [
                'added' => array_map(static fn ($item): string => $item->name, $changes->added),
                'changed' => array_map(static fn ($change): array => [
                    'name' => $change->item->name, 'old' => $change->before['sizes'] ?? null, 'new' => $change->item->sizes,
                ], $changes->changed),
                'retired' => array_map(static fn ($item): string => $item->name, $changes->retired),
            ],
        ]]);
    }

    public function import(Request $request, ImportMenu $import): RedirectResponse
    {
        $placeId = $this->placeId($request, true);
        $rawCard = $request->input('card');
        try {
            $payload = is_string($rawCard)
                ? json_decode($rawCard, true, 512, JSON_THROW_ON_ERROR)
                : $request->array('card');
        } catch (JsonException) {
            abort(422, 'La carte doit être un JSON valide.');
        }
        abort_unless(is_array($payload), 422, 'La carte est invalide.');
        $import->handle($placeId, MenuCard::fromArray($payload), $this->admin($request));

        return to_route('admin.cards')->with('success', 'Carte enregistrée.');
    }

    public function updateMenuItem(UpdateMenuItemRequest $request, string $menuItem, UpdateMenuItem $update): RedirectResponse
    {
        $update->handleAsAdmin($menuItem, $request->changes(), $this->admin($request));

        return back()->with('success', 'Prix modifié.');
    }

    private function admin(Request $request): ?User
    {
        $admin = $request->user('web');

        return $admin instanceof User ? $admin : null;
    }

    private function placeId(Request $request, bool $required = false): string
    {
        $value = $request->input('placeId');
        abort_if($value !== null && ! is_string($value), 422, 'Le lieu est invalide.');
        $placeId = is_string($value) ? $value : '';
        abort_if(($required || $placeId !== '') && ! Str::isUuid($placeId), 422, 'Le lieu est invalide.');

        return $placeId;
    }

    /** @return array<string, mixed> le lieu choisi reste affiché, avec sa carte, avant et après l'aperçu */
    private function cardsOf(string $placeId): array
    {
        return [
            'page' => 'cards',
            'places' => Place::query()->select(['id', 'name', 'type', 'address', 'latitude', 'longitude'])
                ->withExists('menuItems')->orderBy('name')->get(),
            'selectedPlaceId' => $placeId,
            'menuItems' => Str::isUuid($placeId)
                ? MenuItem::query()->select(['id', 'place_id', 'name', 'category', 'sizes', 'section', 'is_retired'])
                    ->where('place_id', $placeId)->orderBy('position')->get()
                : [],
        ];
    }

    /** @return array<string, mixed> */
    private function cardPayload(Request $request): array
    {
        $raw = $request->file('file')?->get();
        abort_if($raw === false, 422, 'Le fichier ne peut pas être lu.');
        $raw ??= $request->string('text')->toString();
        abort_if(strlen($raw) > (int) config('admin.max_import_bytes'), 422, 'La carte dépasse la taille maximale de 2 Mo.');

        try {
            $content = json_decode($raw, true, 512, JSON_THROW_ON_ERROR);
        } catch (JsonException) {
            abort(422, 'La carte doit être un JSON valide.');
        }

        abort_unless(is_array($content), 422, 'La carte est invalide.');

        return $content;
    }
}
