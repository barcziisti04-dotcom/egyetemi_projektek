<?php

namespace App\Http\Controllers;

use App\Models\Event;
use App\Models\User;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\Gate;
use Illuminate\Support\Facades\Session;

class EventAdminController extends Controller
{
    public function show(Event $event)
    {
        Gate::authorize('manage', $event);

        $participants = $event->users()->orderBy('name')->get();
        $availableUsers = User::whereNotIn('id', $participants->pluck('id'))->orderBy('name')->get();

        return view('events.admin', [
            'event' => $event,
            'participants' => $participants,
            'availableUsers' => $availableUsers,
        ]);
    }

    public function store(Request $request, Event $event)
    {
        Gate::authorize('manage', $event);

        $validated = $request->validate(
            ['user_id' => 'required|integer|exists:users,id'],
            [
                'user_id.required' => 'Válassz felhasználót!',
                'user_id.integer' => 'A kiválasztott felhasználó érvénytelen!',
                'user_id.exists' => 'A kiválasztott felhasználó nem létezik!',
            ]
        );

        if ($event->users()->where('users.id', $validated['user_id'])->exists()) {
            Session::flash('error', 'Ez a felhasználó már jelentkezett az eseményre.');
        } elseif ($event->freeSeats() === 0) {
            Session::flash('error', 'Az esemény betelt, nem lehet több felhasználót feljelentkeztetni.');
        } else {
            $event->users()->attach($validated['user_id'], ['paid_at' => null]);
            Session::flash('success', 'A felhasználó feljelentkeztetve.');
        }

        return redirect()->route('events.admin', ['event' => $event]);
    }

    public function markPaid(Event $event, User $user)
    {
        Gate::authorize('manage', $event);

        $registration = $event->users()->where('users.id', $user->id)->first();

        if ($registration === null) {
            Session::flash('error', 'Ez a felhasználó nincs jelentkezve az eseményre.');
        } elseif (! $event->isPaidEvent()) {
            Session::flash('error', 'Ingyenes eseménynél nincs mit elkönyvelni.');
        } elseif ($registration->pivot->paid_at !== null) {
            Session::flash('error', $user->name . ' befizetése már el van könyvelve.');
        } else {
            $event->users()->updateExistingPivot($user->id, ['paid_at' => now()]);
            Session::flash('success', $user->name . ' befizetése elkönyvelve.');
        }

        return redirect()->route('events.admin', ['event' => $event]);
    }

    public function destroy(Event $event, User $user)
    {
        Gate::authorize('manage', $event);

        if ($event->users()->detach($user->id) === 0) {
            Session::flash('error', 'Ez a felhasználó nem volt jelentkezve.');
        } else {
            Session::flash('success', $user->name . ' eltávolítva az eseményről.');
        }

        return redirect()->route('events.admin', ['event' => $event]);
    }
}
