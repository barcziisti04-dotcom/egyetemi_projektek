<?php

namespace App\Http\Controllers;

use App\Models\Event;
use Illuminate\Support\Facades\Auth;
use Illuminate\Support\Facades\Session;

class RegistrationController extends Controller
{
    public function store(Event $event)
    {
        $user = Auth::user();

        if ($event->hasStarted()) {
            Session::flash('error', 'Erre az eseményre már nem lehet jelentkezni, mert elkezdődött.');
        } elseif ($event->users()->where('users.id', $user->id)->exists()) {
            Session::flash('error', 'Erre az eseményre már jelentkeztél.');
        } elseif ($event->freeSeats() === 0) {
            Session::flash('error', 'Az esemény betelt.');
        } else {
            $event->users()->attach($user->id, ['paid_at' => null]);
            Session::flash('success', 'Sikeresen jelentkeztél: ' . $event->title);
        }

        return redirect()->back();
    }

    public function destroy(Event $event)
    {
        $user = Auth::user();

        if ($event->hasStarted()) {
            Session::flash('error', 'Az esemény már elkezdődött, a jelentkezés nem vonható vissza.');
        } elseif ($event->users()->detach($user->id) === 0) {
            Session::flash('error', 'Erre az eseményre nem voltál jelentkezve.');
        } else {
            Session::flash('success', 'Visszavontad a jelentkezésedet: ' . $event->title);
        }

        return redirect()->back();
    }
}
