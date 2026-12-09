@extends('layout')
@section('title', $event->title . ' szerkesztése')

@section('content')
    <h2>{{ $event->title }} szerkesztése</h2>
    <form action="{{ route('events.update', ['event' => $event]) }}" method="POST" enctype="multipart/form-data">
        @csrf
        @method('PATCH')
        @include('events.form', ['event' => $event])
        <button type="submit" class="btn">Mentés</button>
        <a href="{{ route('events.index') }}" class="ml-2">Mégse</a>
    </form>
@endsection
