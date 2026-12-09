@extends('layout')
@section('title', $eventType->name . ' szerkesztése')

@section('content')
    <h2>{{ $eventType->name }} szerkesztése</h2>
    <form action="{{ route('event-types.update', ['event_type' => $eventType]) }}" method="POST">
        @csrf
        @method('PATCH')
        @include('event-types.form', ['eventType' => $eventType])
        <button type="submit" class="btn">Mentés</button>
        <a href="{{ route('event-types.index') }}" class="ml-2">Mégse</a>
    </form>
@endsection
