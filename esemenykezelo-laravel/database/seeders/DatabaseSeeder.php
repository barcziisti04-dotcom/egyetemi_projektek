<?php

namespace Database\Seeders;

use App\Models\Event;
use App\Models\EventType;
use App\Models\User;
use Illuminate\Database\Console\Seeds\WithoutModelEvents;
use Illuminate\Database\Seeder;
use Illuminate\Support\Carbon;
use Illuminate\Support\Collection;
use Illuminate\Support\Facades\File;
use Illuminate\Support\Facades\Storage;
use Illuminate\Support\Str;

class DatabaseSeeder extends Seeder
{
    use WithoutModelEvents;

    /**
     * Seed the application's database.
     */
    public function run(): void
    {
        Storage::disk('public')->deleteDirectory('events');

        $imageDir = database_path('seeders/images');
        $sampleImages = File::isDirectory($imageDir) ? File::files($imageDir) : [];

        $users = User::factory(14)->create();
        $users->push(User::factory()->create(['email' => 'user@esemeny.hu']));
        $users->push(User::factory()->create(['email' => 'admin@esemeny.hu', 'is_admin' => true]));

        EventType::factory(5)->create();

        Event::factory(30)->create()->each(function (Event $event) use ($users, $sampleImages) {
            $this->attachCoverImage($event, $sampleImages);
            $count = fake()->numberBetween(0, min($event->capacity, $users->count()));
            $this->registerUsers($event, $users->random($count));
        });

        $start = now()->addDays(fake()->numberBetween(3, 20))->setTime(18, 0);
        $fullEvent = Event::factory()->create(['starts_at' => $start, 'ends_at' => $start->copy()->addHours(3)]);
        $this->attachCoverImage($fullEvent, $sampleImages);
        $this->registerUsers($fullEvent, $users->random(min($fullEvent->capacity, $users->count())));

        Event::factory(2)->create([
            'starts_at' => now()->addDays(30)->setTime(10, 0),
            'ends_at' => now()->addDays(30)->setTime(12, 0),
        ])->each->delete();

        EventType::factory()->create();
    }

    private function registerUsers(Event $event, Collection $users): void
    {
        foreach ($users as $user) {
            $registeredAt = Carbon::instance(fake()->dateTimeBetween('-3 months', 'now'));
            $paidAt = $event->isPaidEvent() && fake()->boolean(60)
                ? Carbon::instance(fake()->dateTimeBetween($registeredAt, 'now'))
                : null;
            $event->users()->attach($user->id, [
                'paid_at' => $paidAt,
                'created_at' => $registeredAt,
                'updated_at' => $paidAt ?? $registeredAt,
            ]);
        }
    }

    private function attachCoverImage(Event $event, array $sampleImages): void
    {
        if (count($sampleImages) === 0 || ! fake()->boolean(75)) {
            return;
        }
        $image = fake()->randomElement($sampleImages);
        $fileName = Str::uuid() . '.' . strtolower($image->getExtension());
        Storage::disk('public')->put('events/' . $fileName, File::get($image->getPathname()));
        $event->update(['cover_image' => $fileName]);
    }
}
