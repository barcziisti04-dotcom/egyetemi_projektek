"""Tests for the persistence layer."""

from __future__ import annotations

from datetime import datetime, timezone
from pathlib import Path

import pandas as pd

from poseidon.persistence import JsonReadingsStore, load_historical_csv
from poseidon.vessel import VesselReading


def test_json_store_round_trip(tmp_path: Path) -> None:
    store = JsonReadingsStore(tmp_path / "readings.json")
    ts = datetime(2025, 5, 1, 0, 0, tzinfo=timezone.utc)
    reading = VesselReading("v1", {"speed_knots": 10.0}, ts)
    store.append(reading)
    loaded = store.load_all()
    assert len(loaded) == 1
    assert loaded[0].vessel_id == "v1"
    assert loaded[0].readings == {"speed_knots": 10.0}


def test_json_store_missing_file_returns_empty(tmp_path: Path) -> None:
    store = JsonReadingsStore(tmp_path / "absent.json")
    assert store.load_all() == []


def test_json_store_corrupt_file_returns_empty(tmp_path: Path) -> None:
    path = tmp_path / "bad.json"
    path.write_text("not json at all")
    store = JsonReadingsStore(path)
    assert store.load_all() == []


def test_load_historical_csv_missing_file(tmp_path: Path) -> None:
    df = load_historical_csv(tmp_path / "missing.csv")
    assert df.empty
    assert set(df.columns) >= {
        "vessel_id", "timestamp", "speed_knots", "draft_m",
        "heading_deg", "fuel_rate_lph",
    }


def test_load_historical_csv_reads_file(tmp_path: Path) -> None:
    csv_path = tmp_path / "h.csv"
    pd.DataFrame(
        [
            {
                "vessel_id": "v1",
                "timestamp": "2025-01-01T00:00:00+00:00",
                "speed_knots": 10.0,
                "draft_m": 8.0,
                "heading_deg": 90.0,
                "fuel_rate_lph": 200.0,
            }
        ]
    ).to_csv(csv_path, index=False)
    df = load_historical_csv(csv_path)
    assert len(df) == 1
