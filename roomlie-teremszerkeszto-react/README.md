# Roomlie – teremszerkesztő (React)

**Tárgy:** Kliensoldali webprogramozás (ELTE IK) – első beadandó

**Élő demó:** https://barcziisti04-dotcom.github.io/egyetemi_projektek/roomlie/

Egyoldalas React alkalmazás egy terem berendezésére. Az asztalokat drag-and-drop módszerrel lehet a terembe helyezni és mozgatni. A program ellenőrzi az ütközéseket, a terem határait és az asztalok helyigényét. A kiválasztott asztal adatai megtekinthetők és módosíthatók, egy kijelző pedig mutatja az asztalok számát és típusonként az átlagos állapotukat. Szerver nem kell hozzá: a kezdeti adatok egy helyi JSON fájlból jönnek.

Ez a [Roomlie asztalfoglaló](../roomlie-asztalfoglalo/) alapja. A második beadandóban ebből lett a REST API-hoz kapcsolódó, bejelentkezéses foglalórendszer.

## Felhasznált tudás

- **React 19 + TypeScript:** funkciók szerint szétbontott komponensek (Terem, Asztal, Részletes nézet, Új asztal űrlap, Összesítő), props és state kezelése, típusos adatmodell
- **Drag-and-drop:** dnd-kit (lehelyezés, áthelyezés, zárolt asztalok)
- **Algoritmusok:** ütközés- és határellenőrzés rácson, a helyigény megsértésének vizuális jelzése, állapot szerinti színezés
- **Űrlapkezelés:** új asztal adatainak bevitele és validálása
- **Eszközök:** Vite (build, `base: './'` a GitHub Pages-hez), ESLint, React Compiler

## Futtatás

```bash
npm install
npm run dev        # http://localhost:5173
npm run build      # statikus build a dist/ mappába
```

A GitHub Pages-re a repó [`pages.yml`](../.github/workflows/pages.yml) workflow-ja automatikusan buildeli és telepíti.
