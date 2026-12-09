@extends('layout')
@section('title', 'Események')

@section('content')
    <h2>Események</h2>

    <form action="{{ route('events.index') }}" method="GET" class="mb-4 p-3 border rounded bg-white">
        <span class="font-bold">Típus:</span>
        @foreach ($eventTypes as $type)
            <label class="mr-3 whitespace-nowrap">
                <input type="checkbox" name="types[]" value="{{ $type->id }}"
                    {{ in_array($type->id, $selectedTypes) ? 'checked' : '' }}>
                <span class="px-2 rounded text-white" style="background-color: {{ $type->color }}">{{ $type->name }}</span>
            </label>
        @endforeach
        <div class="mt-2">
            <label>
                <input type="checkbox" name="show_past" value="1" {{ $showPast ? 'checked' : '' }}>
                Korábbi események megjelenítése
            </label>
            <button type="submit" class="btn ml-2">Szűrés</button>
            <a href="{{ route('events.index') }}" class="ml-2">Szűrés törlése</a>
        </div>
    </form>

    @forelse ($events as $event)
        <div class="border rounded p-3 mb-3 flex flex-col sm:flex-row gap-4 bg-white">
            @if ($event->coverUrl())
                <img src="{{ $event->coverUrl() }}" alt="{{ $event->title }}" class="w-48 h-32 object-cover rounded">
            @else
                <div class="w-48 h-32 bg-gray-200 rounded flex items-center justify-center text-sm text-gray-600">Nincs borítókép</div>
            @endif

            <div>
                <h3 class="!py-0">{{ $event->title }}</h3>
                <span class="px-2 rounded text-white" style="background-color: {{ $event->eventType->color }}">
                    {{ $event->eventType->name }}
                </span>
                <p>Időpont: {{ $event->starts_at->format('Y.m.d. H:i') }} – {{ $event->ends_at->format('Y.m.d. H:i') }}</p>
                <p>Részvételi díj: {{ $event->formattedPrice() }}</p>
                <p>Férőhely: {{ $event->capacity }} fő, ebből szabad: <strong>{{ $event->freeSeats() }}</strong></p>

                @auth
                    @if (in_array($event->id, $registeredEventIds))
                        <p class="text-green-700">Jelentkeztél erre az eseményre.</p>
                        @unless ($event->hasStarted())
                            <form action="{{ route('events.unregister', ['event' => $event]) }}" method="POST">
                                @csrf
                                @method('DELETE')
                                <button type="submit" class="btn">Jelentkezés visszavonása</button>
                            </form>
                        @endunless
                    @elseif ($event->hasStarted())
                        <p class="text-gray-600">Az esemény már elkezdődött, nem lehet jelentkezni.</p>
                    @elseif ($event->freeSeats() === 0)
                        <p class="text-red-700">Az esemény betelt.</p>
                    @else
                        <form action="{{ route('events.register', ['event' => $event]) }}" method="POST">
                            @csrf
                            <button type="submit" class="btn">Jelentkezés</button>
                        </form>
                    @endif
                @endauth
                @guest
                    <p><a href="{{ route('login') }}">Jelentkezz be</a> az eseményre való jelentkezéshez.</p>
                @endguest

                <div class="mt-2 flex flex-wrap items-center gap-3">
                    @can('manage', $event)
                        <a href="{{ route('events.admin', ['event' => $event]) }}">Adminisztráció</a>
                    @endcan
                    @can('update', $event)
                        <a href="{{ route('events.edit', ['event' => $event]) }}">Szerkesztés</a>
                    @endcan
                    @can('delete', $event)
                        @if ($event->canBeArchived())
                            <form action="{{ route('events.destroy', ['event' => $event]) }}" method="POST"
                                  onsubmit="return confirm('Biztosan archiválod az eseményt?')">
                                @csrf
                                @method('DELETE')
                                <button type="submit" class="btn-danger">Archiválás</button>
                            </form>
                        @endif
                    @endcan
                </div>
            </div>
        </div>
    @empty
        <p>Nincs a feltételeknek megfelelő esemény.</p>
    @endforelse

    {{ $events->links() }}
@endsection
