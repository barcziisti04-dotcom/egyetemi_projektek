# Eseménykezelő webalkalmazás

**Tárgy:** Szerveroldali webprogramozás (ELTE IK) – Laravel beadandó

Webalkalmazás események meghirdetésére és kezelésére. A felhasználók böngészhetik az eseményeket és jelentkezhetnek rájuk. A szervezők eseményeket hozhatnak létre, módosíthatnak és törölhetnek, és saját adminisztrációs oldalon követhetik a jelentkezőket. Statisztikai oldal is tartozik hozzá.

## Felhasznált tudás

- **Laravel 13 (PHP 8.3):** MVC felépítés, controllerek, route-ok
- **Adatbázis:** migrációk, Eloquent ORM és kapcsolatok (`hasMany`, `belongsToMany`), seederek és factoryk (Faker)
- **Hitelesítés és jogosultság:** Laravel Breeze (regisztráció, bejelentkezés, profil), Policy-k és Gate-ek
- **Űrlapkezelés:** Form Request validáció, fájl- (kép-) feltöltés a `Storage` használatával
- **Nézetek:** Blade sablonok és komponensek, Tailwind CSS, lapozás
- **Funkciók:** CRUD műveletek, jelentkezés eseményre, eseménytípusok kezelése, statisztikák
- **Eszközök:** Composer, npm/Vite, PHPUnit

## Futtatás

```bash
composer install
npm install && npm run build
cp .env.example .env
php artisan key:generate
php artisan migrate --seed
php artisan storage:link
php artisan serve          # http://localhost:8000
```
