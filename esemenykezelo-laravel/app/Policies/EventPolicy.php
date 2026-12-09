<?php

namespace App\Policies;

use App\Models\Event;
use App\Models\User;

class EventPolicy
{
    public function viewAny(?User $user): bool
    {
        return true;
    }

    public function create(User $user): bool
    {
        return $user->is_admin;
    }

    public function update(User $user, Event $event): bool
    {
        return $user->is_admin;
    }

    public function delete(User $user, Event $event): bool
    {
        return $user->is_admin;
    }

    public function manage(User $user, Event $event): bool
    {
        return $user->is_admin;
    }

    public function viewStatistics(User $user): bool
    {
        return $user->is_admin;
    }

    public function restore(User $user, Event $event): bool
    {
        return false;
    }

    public function forceDelete(User $user, Event $event): bool
    {
        return false;
    }
}
