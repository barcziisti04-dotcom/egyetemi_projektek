@extends('layout')
@section('title', 'Új esemény')

@section('content')
    <h2>Új esemény létrehozása</h2>
    <form action="{{ route('events.store') }}" method="POST" enctype="multipart/form-data">
        @csrf
        @include('events.form', ['event' => null])
        <button type="submit" class="btn">Mentés</button>
        <a href="{{ route('events.index') }}" class="ml-2">Mégse</a>
    </form>
@endsection
