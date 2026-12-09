<?php

namespace App\Http\Controllers;

use App\Models\Event;
use App\Models\EventType;
use Illuminate\Support\Collection;
use Illuminate\Support\Facades\Gate;

class StatisticsController extends Controller
{
    public function index()
    {
        Gate::authorize('viewStatistics', Event::class);

        $events = Event::with('users')->get();

        $overall = $this->calculate($events);

        $byType = EventType::orderBy('name')->get()
            ->map(fn (EventType $type) => [
                'type' => $type,
                'stats' => $this->calculate($events->where('event_type_id', $type->id)),
            ])
            ->sortByDesc(fn (array $row) => $row['stats']['registration_count'])
            ->values();

        return view('statistics.index', ['overall' => $overall, 'byType' => $byType]);
    }

    private function calculate(Collection $events): array
    {
        $eventCount = $events->count();
        $registrationCount = $events->sum(fn (Event $event) => $event->users->count());
        $revenue = $events->sum(
            fn (Event $event) => $event->users->whereNotNull('pivot.paid_at')->count() * $event->price
        );
        $totalCapacity = $events->sum('capacity');

        return [
            'event_count' => $eventCount,
            'registration_count' => $registrationCount,
            'avg_registrations' => $eventCount > 0 ? $registrationCount / $eventCount : 0,
            'revenue' => $revenue,
            'avg_revenue' => $eventCount > 0 ? $revenue / $eventCount : 0,
            'utilization' => $totalCapacity > 0 ? $registrationCount / $totalCapacity * 100 : 0,
        ];
    }
}
