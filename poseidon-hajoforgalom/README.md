# Project Poseidon – hajóforgalom-monitorozó backend

**Tárgy:** Python (ELTE IK) – félévzáró beadandó

Backend az Északi- és a Balti-tengeren közlekedő 15 kereskedelmi hajó AIS-telemetriájának fogadására, tárolására, elemzésére és megjelenítésére. Tartozik hozzá egy valós idejű interaktív térkép, hajónkénti idősoros grafikonok és havi eloszlásdiagramok.

## Felhasznált tudás

- **Webes API fejlesztés:** FastAPI, típusos REST végpontok, Swagger UI, modern `lifespan` kezelés (`@asynccontextmanager`)
- **Adatvalidáció:** Pydantic v2 DTO-k (`strict`, `extra="forbid"`), egyedi kivételek és HTTP hibakezelés
- **Szoftverarchitektúra:** Clean Architecture (web / szolgáltatás / adat réteg), Domain-Driven Design, Dependency Injection (`Annotated[T, Depends()]`), DTO-k és domain modellek szétválasztása
- **Adatfeldolgozás:** pandas (pyarrow backend, method chaining, named aggregation), vektorizált tisztítás, hibás szenzoradatok szűrése, reguláris kifejezések (WKT koordináták parszolása named capture groupokkal)
- **Adatgenerálás:** NumPy véletlenszám-generálás (szezonális trendek, Gauss-zaj), 131 400 soros éves idősor
- **Vizualizáció:** Plotly (`scatter_map` / MapLibre térkép, range slideres idősor, 100%-os halmozott oszlopdiagram)
- **Tesztelés és kódminőség:** pytest, FastAPI `TestClient`, `dependency_overrides`, coverage, ruff linter, szigorú mypy típusellenőrzés
- **Egyéb:** OOP, JSON fájlkezelés, konfigurációvezérelt működés, `uv` csomagkezelő

## Futtatás

```bash
uv sync
uv run python data_generator.py   # előállítja a data/historical_readings.csv fájlt
./run.sh                          # http://localhost:8000
uv run pytest                     # tesztek
```

> A generált `historical_readings.csv` (~9 MB) nincs a repóban, a fenti paranccsal állítható elő.

---

## Technikai részletek (eredeti dokumentáció)

## Endpoints

| Method | Path                              | Description                          |
| ------ | --------------------------------- | ------------------------------------ |
| GET    | `/`                               | Welcome page                         |
| GET    | `/docs`                           | Swagger UI                           |
| GET    | `/status`                         | System health (JSON)                 |
| POST   | `/report`                         | Telemetry ingestion                  |
| GET    | `/map`                            | Real-time interactive map            |
| GET    | `/history/{vessel_id}`            | Time-series chart for one vessel     |
| GET    | `/distribution/{year}/{month}`    | 100 %-stacked bar by flag state      |

### Examples

```bash
# Status
curl http://localhost:8000/status

# Ingest telemetry
curl -X POST http://localhost:8000/report \
     -H 'Content-Type: application/json' \
     -d '{"vessel_id":"vessel_rotterdam_001","readings":{"speed_knots":18.4,"draft_m":11.2,"heading_deg":274,"fuel_rate_lph":310}}'

# Open the map in your browser
open http://localhost:8000/map

# Time-series for a single vessel
open http://localhost:8000/history/vessel_hamburg_001

# Distribution chart for February 2025
open http://localhost:8000/distribution/2025/2
```

## Architecture

```
┌─────────────── Web Layer (main.py) ───────────────┐
│  FastAPI routes, lifespan, HTTP exceptions only.  │
└────────────────────┬──────────────────────────────┘
                     │ Annotated[T, Depends()]
┌────────────────────▼──────────────────────────────┐
│       Service Layer (vessel_manager.py)            │
│  Business logic, authorisation, state, exceptions. │
└────────────────────┬──────────────────────────────┘
                     │
┌────────────────────▼──────────────────────────────┐
│            Data Layer (persistence.py)             │
│  JSON store + historical CSV reader.               │
└────────────────────────────────────────────────────┘
```

Other key modules:

- `vessel.py`     — plain Python **domain models** (`VesselReading`, `VesselInfo`).
- `models.py`     — Pydantic v2 **DTOs** (`strict=True`, `extra="forbid"`).
- `data_cleaning.py` — vectorised pandas, named aggregation, WKT batch parsing.
- `config_loader.py` — single-string WKT regex parsing (Flavour 1, named groups).
- `visualization.py` — `px.scatter_map` (MapLibre) with shared 4-tier palette.
- `temporal_visualization.py` — range-slider time-series and 100 %-stacked bars.
- `dependencies.py` — `Annotated[T, Depends(get_X)]` providers.

## Testing

```bash
uv run pytest
```

Tests use `TestClient` + `app.dependency_overrides` exclusively — no module globals
are mutated. The `VesselManager.for_tests(tmp_path)` factory builds a minimal manager
with two vessels and 48 hours of synthetic data so the tests are deterministic.

## Code quality

```bash
uv run ruff check src tests
uv run ruff format src tests
uv run mypy src
```

## Verification checklist

- [x] `uv sync` installs cleanly
- [x] All 7 endpoints respond as documented
- [x] `uv run pytest` exercises ≥ 80 % of `src/poseidon`
- [x] No hard-coded thresholds, paths, or vessel IDs in `src/`
- [x] WKT parsed twice — single-string (regex) and vectorised (`str.extract`)
- [x] `px.scatter_map` (MapLibre) is used; `scatter_mapbox` is NOT
- [x] FastAPI `lifespan` is used; `@app.on_event` is NOT
- [x] Pydantic v2 `ConfigDict(strict=True, extra="forbid")` on the ingest DTO
- [x] pandas operations are vectorised; no per-row Python loops in cleaning

## Project layout

```
poseidon/
├── config/
│   ├── server_config.json
│   └── vessels.json
├── data/
│   ├── historical_readings.csv        # generated by data_generator.py
│   └── readings.json                  # created on first ingest
├── src/poseidon/
│   ├── __init__.py
│   ├── main.py
│   ├── dependencies.py
│   ├── vessel_manager.py
│   ├── vessel.py
│   ├── models.py
│   ├── data_cleaning.py
│   ├── config_loader.py
│   ├── persistence.py
│   ├── visualization.py
│   └── temporal_visualization.py
├── tests/
│   ├── conftest.py
│   ├── test_config_loader.py
│   ├── test_models.py
│   ├── test_vessel.py
│   ├── test_data_cleaning.py
│   ├── test_persistence.py
│   ├── test_vessel_manager.py
│   ├── test_api_endpoints.py
│   ├── test_history.py
│   └── test_distribution.py
├── data_generator.py
├── pyproject.toml
├── run.sh
└── README.md
```
