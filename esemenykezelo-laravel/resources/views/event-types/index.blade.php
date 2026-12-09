@extends('layout')
@section('title', 'Eseménytípusok')

@section('content')
    <h2>Eseménytípusok</h2>
    <p class="mb-2"><a href="{{ route('event-types.create') }}">+ Új eseménytípus</a></p>

    <table class="border bg-white">
        <thead>
            <tr class="text-left">
                <th>Név</th>
                <th>Szín</th>
                <th>Események</th>
                <th>Műveletek</th>
            </tr>
        </thead>
        <tbody>
            @forelse ($eventTypes as $type)
                <tr class="border-t">
                    <td>{{ $type->name }}</td>
                    <td><span class="px-3 rounded" style="background-color: {{ $type->color }}">&nbsp;</span> {{ $type->color }}</td>
                    <td class="text-right">{{ $type->events_count }}</td>
                    <td class="flex items-center gap-3">
                        <a href="{{ route('event-types.edit', ['event_type' => $type]) }}">Szerkesztés</a>
                        <form action="{{ route('event-types.destroy', ['event_type' => $type]) }}" method="POST"
                              onsubmit="return confirm('Biztosan törlöd a típust?')">
                            @csrf
                            @method('DELETE')
                            <button type="submit" class="btn-danger">Törlés</button>
                        </form>
                    </td>
                </tr>
            @empty
                <tr><td colspan="4">Még nincs eseménytípus.</td></tr>
            @endforelse
        </tbody>
    </table>
@endsection
