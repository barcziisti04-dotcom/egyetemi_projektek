<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Attributes\Fillable;
use Illuminate\Database\Eloquent\Factories\HasFactory;
use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Eloquent\SoftDeletes;
use Illuminate\Support\Facades\Storage;

#[Fillable(['title', 'starts_at', 'ends_at', 'capacity', 'price', 'cover_image', 'event_type_id'])]
class Event extends Model
{
    use HasFactory, SoftDeletes;

    protected function casts(): array
    {
        return [
            'starts_at' => 'datetime',
            'ends_at' => 'datetime',
            'capacity' => 'integer',
            'price' => 'integer',
        ];
    }

    public function eventType()
    {
        return $this->belongsTo(EventType::class);
    }

    public function users()
    {
        return $this->belongsToMany(User::class)->withPivot('paid_at')->withTimestamps();
    }

    public function registrationCount(): int
    {
        return $this->users_count ?? $this->users()->count();
    }

    public function freeSeats(): int
    {
        return max(0, $this->capacity - $this->registrationCount());
    }

    public function hasStarted(): bool
    {
        return $this->starts_at->isPast();
    }

    public function isPaidEvent(): bool
    {
        return $this->price > 0;
    }

    public function canBeArchived(): bool
    {
        return ! $this->hasStarted() && $this->registrationCount() === 0;
    }

    public function coverUrl(): ?string
    {
        return $this->cover_image !== null
            ? Storage::disk('public')->url('events/' . $this->cover_image)
            : null;
    }

    public function formattedPrice(): string
    {
        return $this->isPaidEvent() ? number_format($this->price, 0, ',', ' ') . ' Ft' : 'Ingyenes';
    }
}
