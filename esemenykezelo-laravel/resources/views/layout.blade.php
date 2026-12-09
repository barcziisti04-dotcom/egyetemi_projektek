<!DOCTYPE html>
<html lang="hu">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Eseménykezelő - @yield('title')</title>
    @vite(['resources/css/app.css', 'resources/js/app.js'])
</head>
<body class="bg-gray-50">
    <div class="site mx-auto container px-4 pb-8">
        <nav class="flex flex-wrap items-center gap-4 py-4 mb-4 border-b">
            <a href="{{ route('events.index') }}" class="text-2xl">Eseménykezelő</a>
            @can('create', App\Models\Event::class)
                <a href="{{ route('events.create') }}">Új esemény</a>
            @endcan
            @can('viewAny', App\Models\EventType::class)
                <a href="{{ route('event-types.index') }}">Eseménytípusok</a>
            @endcan
            @can('viewStatistics', App\Models\Event::class)
                <a href="{{ route('statistics') }}">Statisztikák</a>
            @endcan

            <div class="ml-auto">
                @guest
                    <a href="{{ route('login') }}">Bejelentkezés</a>
                    <a href="{{ route('register') }}" class="ml-2">Regisztráció</a>
                @endguest
                @auth
                    Szia, {{ Auth::user()->name }}!
                    @if (Auth::user()->is_admin) (admin) @endif
                    <a href="{{ route('profile.edit') }}" class="ml-2">Profil</a>
                    <form action="{{ route('logout') }}" method="POST" class="inline ml-2">
                        @csrf
                        <a href="#" onclick="event.preventDefault(); this.closest('form').submit()">Kijelentkezés</a>
                    </form>
                @endauth
            </div>
        </nav>

        @if (Session::has('success'))
            <div class="bg-green-300 rounded mb-2 py-2 text-center">{{ Session::get('success') }}</div>
        @endif
        @if (Session::has('error'))
            <div class="bg-red-300 rounded mb-2 py-2 text-center">{{ Session::get('error') }}</div>
        @endif

        @yield('content')
    </div>
</body>
</html>
