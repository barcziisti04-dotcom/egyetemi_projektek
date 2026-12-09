@extends('layout')
@section('title', 'Új eseménytípus')

@section('content')
    <h2>Új eseménytípus</h2>
    <form action="{{ route('event-types.store') }}" method="POST">
        @csrf
        @include('event-types.form', ['eventType' => null])
        <button type="submit" class="btn">Mentés</button>
        <a href="{{ route('event-types.index') }}" class="ml-2">Mégse</a>
    </form>
@endsection
