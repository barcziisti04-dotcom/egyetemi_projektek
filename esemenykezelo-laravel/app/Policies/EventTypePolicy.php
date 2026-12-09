<?php

namespace App\Policies;

use App\Models\EventType;
use App\Models\User;

class EventTypePolicy
{
    public function viewAny(User $user): bool
    {
        return $user->is_admin;
    }

    public function create(User $user): bool
    {
        return $user->is_admin;
    }

    public function update(User $user, EventType $eventType): bool
    {
        return $user->is_admin;
    }

    public function delete(User $user, EventType $eventType): bool
    {
        return $user->is_admin;
    }
}
