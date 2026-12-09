<?php

namespace App\Http\Controllers;

use App\Models\EventType;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\Gate;
use Illuminate\Support\Facades\Session;

class EventTypeController extends Controller
{
    public function index()
    {
        Gate::authorize('viewAny', EventType::class);
        $eventTypes = EventType::withCount('events')->orderBy('name')->get();

        return view('event-types.index', ['eventTypes' => $eventTypes]);
    }

    public function create()
    {
        Gate::authorize('create', EventType::class);
        return view('event-types.create');
    }

    public function store(Request $request)
    {
        Gate::authorize('create', EventType::class);
        $validated = $request->validate([
            'name' => 'required|string|max:255|unique:event_types,name',
            'color' => 'required|hex_color',
        ], $this->messages());

        $eventType = EventType::create($validated);

        Session::flash('success', 'A(z) "' . $eventType->name . '" típus létrehozva!');
        return redirect()->route('event-types.index');
    }

    public function edit(EventType $eventType)
    {
        Gate::authorize('update', $eventType);
        return view('event-types.edit', ['eventType' => $eventType]);
    }

    public function update(Request $request, EventType $eventType)
    {
        Gate::authorize('update', $eventType);
        $validated = $request->validate([
            'name' => 'required|string|max:255|unique:event_types,name,' . $eventType->id,
            'color' => 'required|hex_color',
        ], $this->messages());

        $eventType->update($validated);

        Session::flash('success', 'A(z) "' . $eventType->name . '" típus módosítva!');
        return redirect()->route('event-types.index');
    }

    public function destroy(EventType $eventType)
    {
        Gate::authorize('delete', $eventType);

        if ($eventType->events()->withTrashed()->exists()) {
            Session::flash('error', 'A(z) "' . $eventType->name . '" típus nem törölhető, mert tartozik hozzá esemény (archivált is számít).');
            return redirect()->route('event-types.index');
        }

        $eventType->delete();

        Session::flash('success', 'A(z) "' . $eventType->name . '" típus törölve.');
        return redirect()->route('event-types.index');
    }

    private function messages(): array
    {
        return [
            'name.required' => 'A típus nevét kötelező megadni!',
            'name.max' => 'A név legfeljebb 255 karakter lehet!',
            'name.unique' => 'Már van ilyen nevű típus!',
            'color.required' => 'Válassz színt!',
            'color.hex_color' => 'A szín formátuma érvénytelen!',
        ];
    }
}
