"""Service layer - business logic, must be usable without FastAPI."""

from __future__ import annotations

import logging
import time
from datetime import datetime, timezone
from pathlib import Path
from typing import Any

import pandas as pd

from poseidon.config_loader import load_server_config, load_vessels
from poseidon.data_cleaning import DataCleaner
from poseidon.persistence import JsonReadingsStore, load_historical_csv
from poseidon.vessel import VesselInfo, VesselReading

logger = logging.getLogger(__name__)


class UnauthorizedVesselError(Exception):
    """Raised when a vessel_id is not in the whitelist."""


class InvalidReportError(Exception):
    """Raised when a report fails shallow validation."""


class VesselManager:
    """Central service for ingestion, retrieval, and state management."""

    def __init__(
        self,
        config: dict[str, Any],
        vessels: list[VesselInfo],
        historical: pd.DataFrame,
        store: JsonReadingsStore,
    ) -> None:
        self.config = config
        self.vessels: dict[str, VesselInfo] = {v.id: v for v in vessels}
        self.historical = historical
        self.store = store
        self.total_reports = 0
        self.last_update: datetime | None = None
        self._start_time = time.monotonic()

        # Hydrate state from existing JSON store
        for reading in self.store.load_all():
            self._apply_reading_to_state(reading)
            self.total_reports += 1

    # ----- factory helpers -----

    @classmethod
    def from_config_files(
        cls,
        server_config_path: str | Path,
        vessels_path: str | Path,
        *,
        base_dir: str | Path | None = None,
    ) -> VesselManager:
        """Build a VesselManager by loading all config files from disk."""
        config = load_server_config(server_config_path)
        vessels = load_vessels(vessels_path)

        base = Path(base_dir) if base_dir else Path(server_config_path).parent.parent
        storage = base / config["storage_file"]
        historical_path = base / config["historical_data_file"]

        raw_hist = load_historical_csv(historical_path)
        cleaned = DataCleaner.clean_historical_batch(raw_hist)

        store = JsonReadingsStore(storage)
        return cls(config=config, vessels=vessels, historical=cleaned, store=store)

    @classmethod
    def for_tests(cls, tmp_path: Path) -> VesselManager:
        """Build a minimal VesselManager wired to a tmp_path for tests."""
        config: dict[str, Any] = {
            "storage_file": "readings.json",
            "historical_data_file": "historical_readings.csv",
            "host": "127.0.0.1",
            "port": 8000,
            "thresholds": {
                "speed_safe": 10.0,
                "speed_moderate": 15.0,
                "speed_danger": 22.0,
                "draft_safe": 6.0,
                "draft_moderate": 9.0,
                "draft_danger": 12.0,
            },
            "map_config": {
                "default_zoom": 5,
                "map_style": "carto-positron",
                "center": {"lat": 54.5, "lon": 8.5},
            },
        }
        vessels = [
            VesselInfo(
                id="vessel_test_001",
                location="POINT(4.4792 51.9225)",
                longitude=4.4792,
                latitude=51.9225,
                metadata={
                    "flag_state": "Netherlands",
                    "home_port": "Rotterdam",
                    "vessel_class": "container",
                    "commissioned_date": "2021-04-12",
                },
            ),
            VesselInfo(
                id="vessel_test_002",
                location="POINT(9.9937 53.5511)",
                longitude=9.9937,
                latitude=53.5511,
                metadata={
                    "flag_state": "Germany",
                    "home_port": "Hamburg",
                    "vessel_class": "container",
                    "commissioned_date": "2022-06-30"
                },
            ),
        ]
        # Build a small synthetic historical frame.
        ts = pd.date_range("2025-02-01", periods=48, freq="h", tz="UTC")
        rows = []
        for v in vessels:
            for t in ts:
                rows.append(
                    {
                        "vessel_id": v.id,
                        "timestamp": t,
                        "speed_knots": 12.0,
                        "draft_m": 8.0,
                        "heading_deg": 90.0,
                        "fuel_rate_lph": 200.0,
                    }
                )
        historical = pd.DataFrame(rows)
        store = JsonReadingsStore(tmp_path / "readings.json")
        return cls(config=config, vessels=vessels, historical=historical, store=store)

    # ----- ingestion -----

    def ingest_report(
        self,
        vessel_id: str,
        readings: dict[str, float],
        timestamp: datetime | None = None,
    ) -> VesselReading:
        """Ingest a telemetry report.

        Raises UnauthorizedVesselError if the vessel is not whitelisted.
        Raises InvalidReportError on shallow validation failure.
        """
        if vessel_id not in self.vessels:
            raise UnauthorizedVesselError(
                f"Vessel {vessel_id!r} is not authorised"
            )

        ok, errors = DataCleaner.validate_report(readings)
        if not ok:
            raise InvalidReportError("; ".join(errors))

        ts = timestamp or datetime.now(timezone.utc)
        reading = VesselReading(
            vessel_id=vessel_id, readings=dict(readings), timestamp=ts
        )
        self.store.append(reading)
        self._apply_reading_to_state(reading)
        self.total_reports += 1
        return reading

    def _apply_reading_to_state(self, reading: VesselReading) -> None:
        vessel = self.vessels.get(reading.vessel_id)
        if vessel is None:
            return
        vessel.last_reading = dict(reading.readings)
        vessel.last_update = reading.timestamp
        self.last_update = reading.timestamp

    # ----- queries -----

    def list_vessels(self) -> list[VesselInfo]:
        return list(self.vessels.values())

    def get_vessel(self, vessel_id: str) -> VesselInfo | None:
        return self.vessels.get(vessel_id)

    def vessel_metadata_frame(self) -> pd.DataFrame:
        """Return a DataFrame indexed by vessel_id with metadata columns."""
        rows = []
        for v in self.vessels.values():
            row = {"vessel_id": v.id, **v.metadata}
            rows.append(row)
        df = pd.DataFrame(rows)
        if df.empty:
            return df
        return df.set_index("vessel_id")

    def history_for_vessel(self, vessel_id: str) -> pd.DataFrame:
        """Return the historical telemetry frame for a single vessel."""
        if self.historical.empty:
            return self.historical
        return self.historical.loc[self.historical["vessel_id"] == vessel_id].copy()

    def active_vessel_count(self) -> int:
        return sum(1 for v in self.vessels.values() if v.last_reading is not None)

    def uptime_seconds(self) -> float:
        return time.monotonic() - self._start_time

    def status(self) -> dict[str, Any]:
        total = len(self.vessels)
        active = self.active_vessel_count()
        if total == 0:
            health = "degraded"
        else:
            ratio = active / total
            health = "healthy" if ratio > 0.0 else "degraded"
        return {
            "status": health,
            "uptime_seconds": self.uptime_seconds(),
            "active_vessels": active,
            "total_reports": self.total_reports,
            "last_update": self.last_update,
        }
