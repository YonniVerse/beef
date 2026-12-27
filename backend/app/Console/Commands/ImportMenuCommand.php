<?php

declare(strict_types=1);

namespace App\Console\Commands;

use App\Domain\Menu\Actions\FindCardPlace;
use App\Domain\Menu\Actions\ImportMenu;
use App\Domain\Menu\Actions\PlanMenuImport;
use App\Domain\Menu\Data\DishChange;
use App\Domain\Menu\Data\MenuCard;
use App\Domain\Menu\Data\MenuChanges;
use App\Domain\Places\Actions\FindPlace;
use App\Domain\Places\Exceptions\PlaceNotFound;
use App\Domain\Places\Models\Place;
use App\Domain\Shared\Exceptions\DomainError;
use Illuminate\Console\Command;
use Illuminate\Support\Facades\File;
use Illuminate\Validation\ValidationException;

final class ImportMenuCommand extends Command
{
    protected $signature = 'menu:import
        {file : Fichier JSON de la carte}
        {--place= : Identifiant du lieu, quand le fichier ne permet pas de le retrouver}
        {--dry-run : Montre les changements sans rien écrire}';

    protected $description = 'Remplace la carte d\'un lieu par celle d\'un fichier';

    public function handle(FindPlace $findPlace, FindCardPlace $findCardPlace, PlanMenuImport $plan, ImportMenu $import): int
    {
        $isDryRun = (bool) $this->option('dry-run');

        try {
            $card = $this->readCard();
            $placeId = $this->option('place');
            $place = is_string($placeId) ? $findPlace->handle($placeId)
                : $findCardPlace->handle($card) ?? throw new PlaceNotFound;
            $place->checkServesFood();
            $changes = $isDryRun ? $plan->handle($place->id, $card) : $import->handle($place->id, $card);
        } catch (ValidationException $exception) {
            $this->error(implode(PHP_EOL, $exception->validator->errors()->all()));

            return self::FAILURE;
        } catch (DomainError $exception) {
            $this->error((string) __('errors.'.$exception::CODE));

            return self::FAILURE;
        }

        $this->show($place, $changes);
        $this->info($isDryRun ? 'Aperçu : rien n\'est écrit.' : 'Carte enregistrée.');

        return self::SUCCESS;
    }

    private function readCard(): MenuCard
    {
        $path = (string) $this->argument('file');
        $content = File::isFile($path) ? File::json($path) : null;

        return is_array($content)
            ? MenuCard::fromArray($content)
            : throw ValidationException::withMessages(['file' => 'Fichier introuvable ou JSON invalide.']);
    }

    private function show(Place $place, MenuChanges $changes): void
    {
        foreach ($changes->added as $item) {
            $this->line("+ {$item->name}");
        }

        [$moved, $edited] = collect($changes->changed)->partition(fn (DishChange $change): bool => $change->isOnlyMoved());

        foreach ($edited as $change) {
            $this->line("~ {$change->item->name} : ".$this->describe($change));
        }

        foreach ($changes->retired as $item) {
            $this->line("- {$item->name}");
        }

        $this->line(sprintf(
            '%s : %d ajouts, %d changements, %d déplacés, %d retraits.',
            $place->name, count($changes->added), $edited->count(), $moved->count(), count($changes->retired),
        ));
    }

    private function describe(DishChange $change): string
    {
        $fields = array_diff_key($change->before, ['position' => true]);

        return implode(', ', array_map(
            fn (string $field): string => sprintf(
                '%s %s -> %s', $field, $this->encode($fields[$field]), $this->encode($change->item->getAttribute($field)),
            ),
            array_keys($fields),
        ));
    }

    private function encode(mixed $value): string
    {
        return json_encode($value, JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES | JSON_THROW_ON_ERROR);
    }
}
