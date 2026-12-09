# GO WEST – jelentkezéskezelő folyamatkezeléssel

**Tárgy:** Operációs rendszerek (ELTE IK) – beadandó

Konzolos C program, amely egy külföldi munkára toborzó szervezet jelentkezőit tartja nyilván (szakma szerint: kőműves, ács, burkoló, programozó). Az adatokat fájlban tárolja. A program a létszámot szakmánként ellenőrzi, a fuvarszervezésnél pedig a jelentkezőket külön gyermekfolyamatok (busz és autó) között osztja szét, amelyek csővezetéken keresztül kommunikálnak a szülőfolyamattal.

## Felhasznált tudás

- **C programozás:** menüvezérelt konzolos alkalmazás, struktúrált adatkezelés, sztringkezelés
- **Fájlkezelés:** jelentkezők felvétele, listázása, módosítása és törlése szöveges fájlban (CRUD)
- **Folyamatkezelés (POSIX):** `fork()` gyermekfolyamatok létrehozása, `wait()` a gyermekek bevárásához
- **Folyamatok közötti kommunikáció:** kétirányú kommunikáció névtelen csővezetékekkel (`pipe()`, `read()`, `write()`), hossz-előtagos üzenetküldés, a nem használt csővégek lezárása
- **Linux rendszerprogramozás:** `unistd.h`, `sys/wait.h`

## Futtatás (Linux)

```bash
gcc -Wall -o gowest gowest.c
./gowest
```

Az `applicants.txt` mintaadatokat tartalmaz.
