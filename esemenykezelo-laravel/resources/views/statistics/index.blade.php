@extends('layout')
@section('title', 'Statisztikák')

@section('content')
    <h2>Statisztikák</h2>

    <h3>Összesítve</h3>
    <table class="border bg-white mb-6">
        <tr><td>Meghirdetett események száma</td><td class="text-right">{{ $overall['event_count'] }}</td></tr>
        <tr class="border-t"><td>Összes jelentkezés</td><td class="text-right">{{ $overall['registration_count'] }}</td></tr>
        <tr class="border-t"><td>Átlagos jelentkezésszám / esemény</td><td class="text-right">{{ number_format($overall['avg_registrations'], 2, ',', ' ') }}</td></tr>
        <tr class="border-t"><td>Összes bevétel</td><td class="text-right">{{ number_format($overall['revenue'], 0, ',', ' ') }} Ft</td></tr>
        <tr class="border-t"><td>Átlagos bevétel / esemény</td><td class="text-right">{{ number_format($overall['avg_revenue'], 2, ',', ' ') }} Ft</td></tr>
        <tr class="border-t"><td>Kapacitáskihasználtság</td><td class="text-right">{{ number_format($overall['utilization'], 1, ',', ' ') }} %</td></tr>
    </table>

    <h3>Eseménytípusonként (jelentkezések száma szerint csökkenő sorrendben)</h3>
    <div class="overflow-x-auto">
        <table class="border bg-white">
            <thead>
                <tr>
                    <th class="text-left">Típus</th>
                    <th>Események</th>
                    <th>Jelentkezések</th>
                    <th>Átl. jelentkezés</th>
                    <th>Bevétel</th>
                    <th>Átl. bevétel</th>
                    <th>Kihasználtság</th>
                </tr>
            </thead>
            <tbody>
                @forelse ($byType as $row)
                    <tr class="border-t">
                        <td><span style="color: {{ $row['type']->color }}">■</span> {{ $row['type']->name }}</td>
                        <td class="text-right">{{ $row['stats']['event_count'] }}</td>
                        <td class="text-right">{{ $row['stats']['registration_count'] }}</td>
                        <td class="text-right">{{ number_format($row['stats']['avg_registrations'], 2, ',', ' ') }}</td>
                        <td class="text-right">{{ number_format($row['stats']['revenue'], 0, ',', ' ') }} Ft</td>
                        <td class="text-right">{{ number_format($row['stats']['avg_revenue'], 2, ',', ' ') }} Ft</td>
                        <td class="text-right">{{ number_format($row['stats']['utilization'], 1, ',', ' ') }} %</td>
                    </tr>
                @empty
                    <tr><td colspan="7">Még nincs eseménytípus.</td></tr>
                @endforelse
            </tbody>
        </table>
    </div>
@endsection
