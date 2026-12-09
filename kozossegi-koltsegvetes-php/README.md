# Budapesti Közösségi Költségvetés – projektszavazó oldal

**Tárgy:** Webprogramozás (ELTE IK) – PHP beadandó

Keretrendszer nélkül, natív PHP-ben készült weboldal. A lakók projektötleteket nyújthatnak be kategóriák szerint, és szavazhatnak rájuk. A projekteket az adminisztrátor hagyja jóvá vagy utasítja el.

## Felhasznált tudás

- **PHP (keretrendszer nélkül):** szerveroldali oldalgenerálás, GET/POST kérések feldolgozása
- **Felhasználókezelés:** regisztráció, bejelentkezés, kijelentkezés, munkamenet-kezelés (`session`), jelszavak hash-elése (`password_hash` / `password_verify`), admin szerepkör
- **Űrlapok:** szerveroldali validáció, hibaüzenetek, űrlapadatok megtartása hiba esetén
- **Adattárolás:** JSON fájl alapú saját tárolóréteg (általános `Storage` osztály és arra épülő tárolók)
- **Funkciók:** projektek listázása, szűrése, létrehozása és módosítása, szavazás, admin jóváhagyás
- **Frontend:** HTML, CSS

## Futtatás

```bash
php -S localhost:8000      # majd: http://localhost:8000
```

Teszt felhasználók a `users.json` fájlban vannak (pl. `admin`).
