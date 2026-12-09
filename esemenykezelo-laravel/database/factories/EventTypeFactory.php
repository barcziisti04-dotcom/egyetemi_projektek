<?php

namespace Database\Factories;

use App\Models\EventType;
use Illuminate\Database\Eloquent\Factories\Factory;

/**
 * @extends Factory<EventType>
 */
class EventTypeFactory extends Factory
{
    public const TYPES = [
        'Koncert' => '#e11d48',
        'Színház' => '#7c3aed',
        'Sport' => '#16a34a',
        'Workshop' => '#ea580c',
        'Konferencia' => '#2563eb',
        'Kiállítás' => '#0d9488',
        'Gasztro' => '#ca8a04',
        'Túra' => '#65a30d',
    ];

    /**
     * Define the model's default state.
     *
     * @return array<string, mixed>
     */
    public function definition(): array
    {
        $name = fake()->unique()->randomElement(array_keys(self::TYPES));

        return [
            'name' => $name,
            'color' => self::TYPES[$name],
        ];
    }
}
