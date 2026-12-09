<?php

use App\Http\Controllers\EventAdminController;
use App\Http\Controllers\EventController;
use App\Http\Controllers\EventTypeController;
use App\Http\Controllers\ProfileController;
use App\Http\Controllers\RegistrationController;
use App\Http\Controllers\StatisticsController;
use Illuminate\Support\Facades\Route;

Route::get('/', fn () => redirect()->route('events.index'));

Route::get('/events', [EventController::class, 'index'])->name('events.index');

Route::middleware('auth')->group(function () {
    Route::resource('events', EventController::class)->except(['index', 'show']);

    Route::post('/events/{event}/registration', [RegistrationController::class, 'store'])->name('events.register');
    Route::delete('/events/{event}/registration', [RegistrationController::class, 'destroy'])->name('events.unregister');

    Route::get('/events/{event}/admin', [EventAdminController::class, 'show'])->name('events.admin');
    Route::post('/events/{event}/admin/users', [EventAdminController::class, 'store'])->name('events.admin.add');
    Route::patch('/events/{event}/admin/users/{user}/paid', [EventAdminController::class, 'markPaid'])->name('events.admin.paid');
    Route::delete('/events/{event}/admin/users/{user}', [EventAdminController::class, 'destroy'])->name('events.admin.remove');

    Route::get('/statistics', [StatisticsController::class, 'index'])->name('statistics');

    Route::resource('event-types', EventTypeController::class)->except(['show']);

    Route::get('/profile', [ProfileController::class, 'edit'])->name('profile.edit');
    Route::patch('/profile', [ProfileController::class, 'update'])->name('profile.update');
    Route::delete('/profile', [ProfileController::class, 'destroy'])->name('profile.destroy');
});

Route::get('/dashboard', fn () => redirect()->route('events.index'))
    ->middleware(['auth', 'verified'])->name('dashboard');

require __DIR__ . '/auth.php';
