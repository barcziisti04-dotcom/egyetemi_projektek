@extends('layout')
@section('title', $event->title . ' – adminisztráció')

@section('content')
    <h2>{{ $event->title }} – adminisztráció</h2>
    <p>
        Típus:
        <span class="px-2 rounded text-white" style="background-color: {{ $event->eventType->color }}">{{ $event->eventType->name }}</span>
        | Időpont: {{ $event->starts_at->format('Y.m.d. H:i') }} – {{ $event->ends_at->format('Y.m.d. H:i') }}
        | Díj: {{ $event->formattedPrice() }}
    </p>
    <p>Férőhely: {{ $event->capacity }} fő, jelentkezett: {{ $participants->count() }} fő, szabad: {{ $event->freeSeats() }}</p>

    <h3>Jelentkezők</h3>
    @if ($participants->isEmpty())
        <p>Még senki nem jelentkezett.</p>
    @else
        <table class="border bg-white">
            <thead>
                <tr class="text-left">
                    <th>Név</th>
                    <th>E-mail</th>
                    <th>Jelentkezés ideje</th>
                    <th>Befizetés</th>
                    <th>Művelet</th>
                </tr>
            </thead>
            <tbody>
                @foreach ($participants as $user)
                    <tr class="border-t">
                        <td>{{ $user->name }}</td>
                        <td>{{ $user->email }}</td>
                        <td>{{ $user->pivot->created_at?->format('Y.m.d. H:i') }}</td>
                        <td>
                            @if (! $event->isPaidEvent())
                                Ingyenes esemény
                            @elseif ($user->pivot->paid_at !== null)
                                <span class="text-green-700">Befizetve ({{ \Illuminate\Support\Carbon::parse($user->pivot->paid_at)->format('Y.m.d. H:i') }})</span>
                            @else
                                <span class="text-red-700">Nincs befizetve</span>
                                <form action="{{ route('events.admin.paid', ['event' => $event, 'user' => $user]) }}" method="POST" class="inline">
                                    @csrf
                                    @method('PATCH')
                                    <button type="submit" class="btn ml-1">Befizetés elkönyvelése</button>
                                </form>
                            @endif
                        </td>
                        <td>
                            <form action="{{ route('events.admin.remove', ['event' => $event, 'user' => $user]) }}" method="POST"
                                  onsubmit="return confirm('Biztosan eltávolítod a felhasználót az eseményről?')">
                                @csrf
                                @method('DELETE')
                                <button type="submit" class="btn-danger">Eltávolítás</button>
                            </form>
                        </td>
                    </tr>
                @endforeach
            </tbody>
        </table>
    @endif

    <h3 class="mt-4">Felhasználó feljelentkeztetése</h3>
    @if ($event->freeSeats() === 0)
        <p>Az esemény betelt.</p>
    @elseif ($availableUsers->isEmpty())
        <p>Nincs több felhasználó, akit fel lehetne jelentkeztetni.</p>
    @else
        <form action="{{ route('events.admin.add', ['event' => $event]) }}" method="POST">
            @csrf
            <select name="user_id">
                <option value="">-- válassz --</option>
                @foreach ($availableUsers as $user)
                    <option value="{{ $user->id }}" {{ old('user_id') == $user->id ? 'selected' : '' }}>
                        {{ $user->name }} ({{ $user->email }})
                    </option>
                @endforeach
            </select>
            <button type="submit" class="btn">Feljelentkeztetés</button>
            @error('user_id') <span class="field-error">{{ $message }}</span> @enderror
        </form>
    @endif

    <p class="mt-4"><a href="{{ route('events.index') }}">Vissza az eseményekhez</a></p>
@endsection
