<?php

namespace App\Http\Controllers;

use App\Http\Requests\EventStoreOrUpdateRequest;
use App\Models\Event;
use App\Models\EventType;
use Illuminate\Http\Request;
use Illuminate\Http\UploadedFile;
use Illuminate\Support\Facades\Auth;
use Illuminate\Support\Facades\Gate;
use Illuminate\Support\Facades\Session;
use Illuminate\Support\Facades\Storage;
use Illuminate\Support\Str;

class EventController extends Controller
{
    public function index(Request $request)
    {
        $selectedTypes = array_values(array_filter((array) $request->input('types', []), 'is_numeric'));
        $showPast = $request->boolean('show_past');

        $query = Event::with('eventType')->withCount('users');

        if (! $showPast) {
            $query->where('starts_at', '>=', now());
        }
        if (count($selectedTypes) > 0) {
            $query->whereIn('event_type_id', $selectedTypes);
        }

        $events = $query->orderBy('starts_at')->paginate(10)->withQueryString();

        $registeredEventIds = Auth::check()
            ? Auth::user()->events()->pluck('events.id')->toArray()
            : [];

        return view('events.index', [
            'events' => $events,
            'eventTypes' => EventType::orderBy('name')->get(),
            'selectedTypes' => $selectedTypes,
            'showPast' => $showPast,
            'registeredEventIds' => $registeredEventIds,
        ]);
    }

    public function create()
    {
        Gate::authorize('create', Event::class);

        return view('events.create', [
            'eventTypes' => EventType::orderBy('name')->get(),
        ]);
    }

    public function store(EventStoreOrUpdateRequest $request)
    {
        Gate::authorize('create', Event::class);
        $validated = $request->validated();

        if ($request->hasFile('cover_image_file')) {
            $validated['cover_image'] = $this->storeCoverImage($request->file('cover_image_file'));
        }

        $event = Event::create($validated);

        Session::flash('success', 'A(z) "' . $event->title . '" esemény létrehozva!');
        return redirect()->route('events.index');
    }

    public function edit(Event $event)
    {
        Gate::authorize('update', $event);

        return view('events.edit', [
            'event' => $event,
            'eventTypes' => EventType::orderBy('name')->get(),
        ]);
    }

    public function update(EventStoreOrUpdateRequest $request, Event $event)
    {
        Gate::authorize('update', $event);
        $validated = $request->validated();

        if ($request->hasFile('cover_image_file')) {
            $oldImage = $event->cover_image;
            $validated['cover_image'] = $this->storeCoverImage($request->file('cover_image_file'));
            if ($oldImage !== null) {
                Storage::disk('public')->delete('events/' . $oldImage);
            }
        }

        $event->update($validated);

        Session::flash('success', 'A(z) "' . $event->title . '" esemény módosítva!');
        return redirect()->route('events.index');
    }

    public function destroy(Event $event)
    {
        Gate::authorize('delete', $event);

        if (! $event->canBeArchived()) {
            Session::flash('error', 'Csak olyan esemény archiválható, amely még nem kezdődött el, és nincs rá jelentkező!');
            return redirect()->back();
        }

        $event->delete();

        Session::flash('success', 'A(z) "' . $event->title . '" esemény archiválva.');
        return redirect()->back();
    }

    private function storeCoverImage(UploadedFile $file): string
    {
        $fileName = Str::uuid() . '.' . $file->extension();
        Storage::disk('public')->put('events/' . $fileName, $file->getContent());
        return $fileName;
    }
}
