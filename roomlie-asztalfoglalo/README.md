# Roomlie – asztalfoglaló webalkalmazás

**Tárgy:** Kliensoldali webprogramozás (ELTE IK)

Egyoldalas React alkalmazás egy terem asztalainak elhelyezésére és időpontra foglalására. A felhasználók regisztrálhatnak, bejelentkezhetnek, asztalt foglalhatnak, és látják a saját foglalásaikat. Az adminisztrátor drag-and-drop módszerrel rendezi el az asztalokat a teremben, és kezeli az összes foglalást.

## Felhasznált tudás

- **React 19 + TypeScript:** komponensalapú felépítés, saját hookok (pl. `useTheme`), típusos adatmodellek
- **Állapotkezelés:** Redux Toolkit (auth slice, typed hookok)
- **Szerverkommunikáció:** TanStack Query (lekérdezések, cache-elés, mutációk), REST API hívások tokenes hitelesítéssel
- **Útvonalkezelés:** React Router (layout, védett és admin oldalak)
- **Interakció:** drag-and-drop (dnd-kit) az asztalok terembe helyezéséhez
- **UI:** Tailwind CSS, reszponzív elrendezés, sötét/világos téma
- **Eszközök:** Vite, ESLint

## Mappaszerkezet

| Mappa | Tartalom |
|---|---|
| `client/` | **Saját munka:** a React kliens |
| `rest-api/` | A kurzus által biztosított backend (Hono, Prisma, SQLite), a kliens futtatásához kell. Részletek: [rest-api/README.md](rest-api/README.md) |

## Futtatás

```bash
# Backend
cd rest-api
npm install
cp .env.example .env
npm run db:setup
npm run dev          # http://localhost:3000 (Swagger: /docs)

# Kliens (új terminálban)
cd client
npm install
cp .env.example .env
npm run dev          # http://localhost:5173
```
