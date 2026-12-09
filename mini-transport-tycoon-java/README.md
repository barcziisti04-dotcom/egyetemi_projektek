# Mini Transport Tycoon – szállítási menedzserjáték

**Tárgy:** Szoftvertechnológia (ELTE IK) – **csoportos projekt**

> Ez a projekt csapatmunkában készült, egy 5 fős fejlesztőcsapat tagjaként. A fejlesztés az egyetem **GitLab** szerverén folyt: a feladatokat issue-kban osztottuk ki, közös repóban dolgoztunk, és GitLab CI/CD pipeline futott (build, tesztek, kódminőség). Ez a mappa a végleges kód másolata, a csapat commit-előzménye a GitLab repóban maradt.

Asztali (Java Swing) gazdasági szimulációs játék. A játékos utakat és megállókat épít egy izometrikus térképen, járműveket vásárol a garázsból, útvonalakat állít be, és árut szállít az ipari létesítmények és a városok között. Közben figyelnie kell a költségvetésre, a napi díjakra és a csőd elkerülésére. A térkép elrendezését egy helyben futó kis nyelvi modell (LLM) generálja, ennek hiányában egy beépített tartalék térkép töltődik be.

## Saját hozzájárulásom

- Járművásárlás a garázsból és útvonal-szerkesztés a Jármű ablakban
- Játékállás mentése és betöltése JSON fájlba (Gson)
- Építési felület: útépítés és megállók elhelyezése
- Idővezérlés (játékidő, gyorsítás, szüneteltetés), csőd kezelése, bevételi feliratok, napi díj, kereszteződések
- Egységtesztek a játékszabályokhoz, az építéshez és közlekedéshez, a perzisztenciához és az időzítőhöz (kb. 900 sor JUnit teszt)
- Verziókezelési karbantartás (`.gitignore`, build-kimenet és helyi fájlok kivétele)

## Felhasznált tudás

- **Csapatmunka és verziókezelés:** Git, GitLab (issue-alapú feladatkiosztás, közös fejlesztés egy repóban, változtatások összefésülése), GitLab CI/CD (build, test, quality stage-ek)
- **Java 17:** objektumorientált tervezés, MVC-szerű rétegzés (`model`, `view`, `persistence`, `timer` csomagok)
- **Grafikus felület:** Java Swing (egyedi rajzolás, izometrikus sprite-ok, minitérkép, dialógusablakok, táblázatmodell)
- **Játéklogika:** szimuláció, időzítés, járművek mozgása és rakománykezelés, gazdasági modell
- **Perzisztencia:** JSON mentés (Gson), SQLite adatbázis JDBC-vel (dicsőségtábla)
- **AI-integráció:** helyi LLM futtatása Java-ból (java-llama.cpp, SmolLM2) procedurális térképgeneráláshoz, tartalék megoldással
- **Tesztelés és minőség:** JUnit 5 (22 tesztosztály), JaCoCo lefedettség, Qodana statikus kódelemzés
- **Build:** Maven

## Futtatás

```bash
mvn compile
mvn exec:java      # a játék indítása
mvn test           # tesztek
```

**Opcionális:** az AI-alapú térképgeneráláshoz töltsd le a `SmolLM2-135M-Instruct-Q4_K_M.gguf` modellt (Hugging Face), és tedd a `data/` mappába. A modell kb. 100 MB, ezért nincs a repóban. Nélküle a játék a beépített tartalék térképet használja.

A grafikák egy része az *Isometric Vehicles 2* (Racoon Media, CC0) csomagból származik.
