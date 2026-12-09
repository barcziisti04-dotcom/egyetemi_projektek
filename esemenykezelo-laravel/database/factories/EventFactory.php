<?php

namespace Database\Factories;

use App\Models\Event;
use App\Models\EventType;
use Illuminate\Database\Eloquent\Factories\Factory;
use Illuminate\Support\Carbon;

/**
 * @extends Factory<Event>
 */
class EventFactory extends Factory
{
    private const TITLES = [
        'Koncert' => ['Jazzest a Dunaparton', 'Rockklub élő zenével', 'Filmzene-gála', 'Akusztikus délután', 'Komolyzenei matiné', 'Egyetemi zenekari koncert'],
        'Színház' => ['Rómeó és Júlia', 'Az ember tragédiája', 'Improvizációs est', 'A padlás', 'Stand-up comedy est', 'Csehov: Sirály'],
        'Sport' => ['Egyetemi futóverseny', 'Röplabda kupa', 'Jóga a szabadban', 'Kosárlabda bajnokság', 'Úszóverseny', 'Teremfoci torna'],
        'Workshop' => ['Laravel kezdőknek', 'Fotózás alapjai', 'Kerámiakészítés', 'Git és GitHub a gyakorlatban', 'Kreatív írás műhely', 'UX tervezés alapjai'],
        'Konferencia' => ['Webfejlesztési konferencia', 'Mesterséges intelligencia napja', 'Fenntarthatósági fórum', 'Startup meetup', 'Kiberbiztonsági szeminárium', 'Oktatás és technológia'],
        'Kiállítás' => ['Kortárs festészet tárlat', 'Fotókiállítás: Budapest régen', 'Design hét', 'Régészeti leletek', 'Tudomány éjszakája', 'Képregény-kiállítás'],
        'Gasztro' => ['Borkóstoló est', 'Street food fesztivál', 'Sajtkóstoló', 'Kávé workshop', 'Pálinkamustra', 'Főzőkurzus: olasz konyha'],
        'Túra' => ['Pilisi teljesítménytúra', 'Éjszakai túra a Budai-hegyekben', 'Börzsönyi kirándulás', 'Kerékpártúra a Balaton körül', 'Gyalogtúra a Mátrában', 'Barlangtúra'],
    ];

    /**
     * Define the model's default state.
     *
     * @return array<string, mixed>
     */
    public function definition(): array
    {
        $start = Carbon::instance(fake()->dateTimeBetween('-2 months', '+3 months'))
            ->setTime(fake()->numberBetween(9, 20), fake()->randomElement([0, 30]));
        $end = $start->copy()->addHours(fake()->numberBetween(1, 6));

        $type = EventType::inRandomOrder()->first();

        return [
            'title' => fake()->randomElement(self::TITLES[$type->name] ?? ['Nyílt nap', 'Közösségi találkozó', 'Évzáró rendezvény']),
            'starts_at' => $start,
            'ends_at' => $end,
            'capacity' => fake()->numberBetween(3, 15),
            'price' => fake()->boolean(60) ? fake()->numberBetween(1, 20) * 500 : 0,
            'cover_image' => null,
            'event_type_id' => $type->id,
        ];
    }
}
