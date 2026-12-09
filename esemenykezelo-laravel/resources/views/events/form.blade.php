<div class="mb-3">
    Esemény neve: @error('title') <span class="field-error">{{ $message }}</span> @enderror<br>
    <input type="text" name="title" value="{{ old('title', $event?->title) }}" class="w-full max-w-xl">
</div>

<div class="mb-3">
    Típus: @error('event_type_id') <span class="field-error">{{ $message }}</span> @enderror<br>
    <select name="event_type_id">
        <option value="">-- válassz --</option>
        @foreach ($eventTypes as $type)
            <option value="{{ $type->id }}" {{ old('event_type_id', $event?->event_type_id) == $type->id ? 'selected' : '' }}>
                {{ $type->name }}
            </option>
        @endforeach
    </select>
    @if ($eventTypes->isEmpty())
        <span>Még nincs eseménytípus – előbb <a href="{{ route('event-types.create') }}">hozz létre egyet</a>!</span>
    @endif
</div>

<div class="mb-3">
    Kezdés: @error('starts_at') <span class="field-error">{{ $message }}</span> @enderror<br>
    <input type="datetime-local" name="starts_at"
           value="{{ old('starts_at', $event?->starts_at?->format('Y-m-d\TH:i')) }}">
</div>

<div class="mb-3">
    Befejezés: @error('ends_at') <span class="field-error">{{ $message }}</span> @enderror<br>
    <input type="datetime-local" name="ends_at"
           value="{{ old('ends_at', $event?->ends_at?->format('Y-m-d\TH:i')) }}">
</div>

<div class="mb-3">
    Férőhelyek száma: @error('capacity') <span class="field-error">{{ $message }}</span> @enderror<br>
    <input type="number" name="capacity" value="{{ old('capacity', $event?->capacity) }}">
</div>

<div class="mb-3">
    Részvételi díj (Ft, 0 = ingyenes): @error('price') <span class="field-error">{{ $message }}</span> @enderror<br>
    <input type="number" name="price" value="{{ old('price', $event?->price ?? 0) }}">
</div>

<div class="mb-3">
    Borítókép (nem kötelező; JPG/PNG/GIF, max. 2 MB):
    @error('cover_image_file') <span class="field-error">{{ $message }}</span> @enderror<br>
    @if ($event?->coverUrl())
        <p>Jelenlegi kép (új kép feltöltésekor lecserélődik):</p>
        <img src="{{ $event->coverUrl() }}" alt="" width="200" class="mb-1">
    @endif
    <input type="file" name="cover_image_file" accept="image/jpeg,image/png,image/gif">
</div>
