<?php

namespace App\Http\Requests;

use Illuminate\Foundation\Http\FormRequest;

class EventStoreOrUpdateRequest extends FormRequest
{
    public function authorize(): bool
    {
        return true;
    }

    public function rules(): array
    {
        $event = $this->route('event');
        $minCapacity = $event ? max(1, $event->users()->count()) : 1;

        return [
            'title' => 'required|string|max:255',
            'event_type_id' => 'required|integer|exists:event_types,id',
            'starts_at' => 'required|date',
            'ends_at' => 'required|date|after:starts_at',
            'capacity' => 'required|integer|min:' . $minCapacity . '|max:100000',
            'price' => 'required|integer|min:0|max:10000000',
            'cover_image_file' => 'nullable|image|mimetypes:image/jpeg,image/png,image/gif|max:2048',
        ];
    }

    public function messages(): array
    {
        return [
            'title.required' => 'Az esemény nevét kötelező megadni!',
            'title.max' => 'Az esemény neve legfeljebb 255 karakter lehet!',
            'event_type_id.required' => 'Válassz eseménytípust!',
            'event_type_id.integer' => 'A kiválasztott eseménytípus érvénytelen!',
            'event_type_id.exists' => 'A kiválasztott eseménytípus nem létezik!',
            'starts_at.required' => 'Add meg a kezdés időpontját!',
            'starts_at.date' => 'A kezdés időpontja érvénytelen!',
            'ends_at.required' => 'Add meg a befejezés időpontját!',
            'ends_at.date' => 'A befejezés időpontja érvénytelen!',
            'ends_at.after' => 'A befejezésnek a kezdés után kell lennie!',
            'capacity.required' => 'Add meg a férőhelyek számát!',
            'capacity.integer' => 'A férőhelyek száma egész szám legyen!',
            'capacity.min' => 'A férőhelyek száma legalább :min legyen (nem lehet kevesebb a már jelentkezettek számánál)!',
            'capacity.max' => 'A férőhelyek száma legfeljebb :max lehet!',
            'price.required' => 'Add meg a részvételi díjat (ingyenes esetén 0)!',
            'price.integer' => 'A részvételi díj egész szám legyen!',
            'price.min' => 'A részvételi díj nem lehet negatív!',
            'price.max' => 'A részvételi díj túl nagy!',
            'cover_image_file.image' => 'Csak képfájl tölthető fel!',
            'cover_image_file.mimetypes' => 'Csak JPG, PNG vagy GIF formátum engedélyezett!',
            'cover_image_file.max' => 'A kép legfeljebb 2 MB lehet!',
            'cover_image_file.uploaded' => 'A kép feltöltése nem sikerült (valószínűleg túl nagy).',
        ];
    }
}
