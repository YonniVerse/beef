<?php

declare(strict_types=1);

namespace App\Http\Requests;

use Illuminate\Foundation\Http\FormRequest;

final class DeclarePhotoRequest extends FormRequest
{
    /** @return array<string, list<string>> */
    public function rules(): array
    {
        return [
            'publicId' => ['required', 'string', 'max:200'],
            'version' => ['required', 'integer:strict', 'min:1'],
            // Non couvert par la preuve : un format faux ne casse que l'affichage de sa propre photo.
            'format' => ['required', 'in:jpg,webp'],
            'signature' => ['required', 'string', 'max:64'],
        ];
    }

    /** @return array{publicId: string, version: int, format: string, signature: string} */
    public function upload(): array
    {
        return [
            'publicId' => $this->string('publicId')->toString(),
            'version' => $this->integer('version'),
            'format' => $this->string('format')->toString(),
            'signature' => $this->string('signature')->toString(),
        ];
    }
}
