<div class="mb-3">
    Név: @error('name') <span class="field-error">{{ $message }}</span> @enderror<br>
    <input type="text" name="name" value="{{ old('name', $eventType?->name) }}">
</div>
<div class="mb-3">
    Szín: @error('color') <span class="field-error">{{ $message }}</span> @enderror<br>
    <input type="color" name="color" value="{{ old('color', $eventType?->color ?? '#3b82f6') }}">
</div>
