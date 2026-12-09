# Metróépítő – böngészős játék

**Tárgy:** Webprogramozás (ELTE IK) – JavaScript beadandó

**Élő demó:** https://barcziisti04-dotcom.github.io/egyetemi_projektek/metroepito/

Egyszemélyes, böngészőben futó táblás játék. Négy fordulóban négy metróvonalat kell megépíteni a húzott kártyák alapján, az állomásokat összekötve. Minden forduló végén pontozás történik (pl. érintett kerületek száma), a játék végén pedig összesítés. A játékszabály a `rules.html` oldalon olvasható.

## Felhasznált tudás

- **Vanilla JavaScript (keretrendszer nélkül):** DOM-manipuláció, eseménykezelés, dinamikusan generált játéktábla
- **Játéklogika:** állapotkezelés, körökre osztott menet, kártyahúzás, szabályellenőrzés (érvényes összeköttetések), pontszámítás
- **Adatkezelés:** állomás- és vonaladatok JSON/JS modulokból
- **Frontend:** szemantikus HTML, CSS (elrendezés, vizuális visszajelzés)
- **Jó gyakorlatok:** a kurzuson elvárt „bad practice”-ek (pl. inline eseménykezelők) elkerülése

## Futtatás

Nyisd meg az `index.html` fájlt böngészőben (vagy indíts egy egyszerű statikus szervert, pl. `npx serve`).
