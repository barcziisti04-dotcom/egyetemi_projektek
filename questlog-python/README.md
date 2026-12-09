# QuestLog – parancssori küldetésnapló

**Tárgy:** Python (ELTE IK) – félévközi beadandó

Parancssori alkalmazás egy kalandjáték küldetéseinek és tárgykészletének (inventory) kezelésére. Megmondja, melyik küldetés teljesíthető a meglévő tárgyakkal, mely tárgyak hiányoznak egy adott küldetéshez, a teljesítéskor pedig levonja a felhasznált tárgyakat.

## Felhasznált tudás

- **Objektumorientált programozás:** `Quest`, `Inventory` és `QuestLogManager` osztályok, felelősségek szétválasztása
- **Algoritmusok:** tervezési elemzés (melyik küldetés teljesíthető), hiányelemzés (gap analysis), küldetés teljesítése a készlet módosításával
- **Fájlkezelés:** JSON beolvasás és mentés, konfigurációs fájl (`config.json`), riportfájl írása, batch parancsfájl feldolgozása
- **Hibakezelés:** `try` / `except` (hiányzó fájlok, hibás bemenet, `EOFError`)
- **Parancssori felület:** `sys.argv` alapú egyparancsos mód és interaktív (`manage`) mód
- **Adatszerkezetek:** szótárak, listák

## Futtatás

```bash
python main.py questList                         # küldetések listája
python main.py questView <név>                    # egy küldetés részletei
python main.py plan                              # teljesíthető küldetések
python main.py questGap <név>                     # hiányzó tárgyak
python main.py questComplete <név>                # küldetés teljesítése
python main.py inventoryProcess batch_commands.txt   # batch feldolgozás
python main.py manage                            # interaktív mód
```
