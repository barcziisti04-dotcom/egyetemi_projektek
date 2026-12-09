# Mozi jegyfoglaló rendszer

**Tárgy:** Objektumelvű programozás (ELTE IK) – nagy beadandó

Egy filmszínház jegyfoglalásait és -vásárlásait modellező konzolos alkalmazás. Több vetítőterem van, eltérő ülésszámmal (sorok betűvel, székek számmal azonosítva). A jegyek előre lefoglalhatók egyedi azonosítóval, a jegyár pedig a film alapárából, a terem típusából (kis, közepes, nagy, VIP) és a néző státuszából (gyerek, diák, felnőtt, nyugdíjas, törzstag) számolódik.

## Felhasznált tudás

- **C# / .NET 8:** konzolos alkalmazás, fájlbeolvasás (filmek, termek)
- **Objektumorientált tervezés:** osztályhierarchia, öröklődés, polimorfizmus, egységbe zárás
- **Tervezési minták:** Visitor minta a terem- és nézőtípustól függő jegyárszámításhoz
- **Modellezés:** UML osztálydiagram, specifikáció, tervezési dokumentáció ([docs/terv-dokumentacio.pdf](docs/terv-dokumentacio.pdf))
- **Tesztelés:** MSTest egységtesztek (`TestProject`)

## Futtatás

```bash
dotnet run --project LV4LXK_NagyBeadando    # bemenet: movies.txt, rooms.txt
dotnet test                                 # tesztek
```
