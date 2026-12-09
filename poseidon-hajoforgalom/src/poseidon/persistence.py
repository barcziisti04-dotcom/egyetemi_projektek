"""Data persistence: JSON for real-time readings, CSV for historical data.

Robust error handling - corrupt or missing files must not crash the server.
"""

from __future__ import annotations

import json
import logging
from pathlib import Path

import pandas as pd

from poseidon.vessel import VesselReading

logger = logging.getLogger(__name__)


class JsonReadingsStore:
    """Append-only JSON file for real-time telemetry persistence."""

    def __init__(self, path: str | Path) -> None:
        self.path = Path(path)
        self.path.parent.mkdir(parents=True, exist_ok=True)

    def load_all(self) -> list[VesselReading]:
        """Hydrate from disk. Returns an empty list on missing/corrupt files."""
        if not self.path.exists():
            logger.info("Storage file %s does not exist - starting fresh", self.path)
            return []
        try:
            with self.path.open("r", encoding="utf-8") as fh:
                raw = json.load(fh)
        except (OSError, json.JSONDecodeError) as exc:
            logger.warning(
                "Could not read %s (%s) - starting fresh", self.path, exc
            )
            return []
        if not isinstance(raw, list):
            logger.warning("Storage file %s is not a JSON array - ignoring", self.path)
            return []
        result: list[VesselReading] = []
        for entry in raw:
            try:
                result.append(VesselReading.from_dict(entry))
            except (KeyError, ValueError, TypeError) as exc:
                logger.warning("Skipping corrupt reading %r: %s", entry, exc)
        return result

    def append(self, reading: VesselReading) -> None:
        """Append a single reading to the JSON store."""
        existing = self.load_all()
        existing.append(reading)
        self._write(existing)

    def replace_all(self, readings: list[VesselReading]) -> None:
        """Overwrite the storage file with the given readings."""
        self._write(readings)

    def _write(self, readings: list[VesselReading]) -> None:
        payload = [r.to_dict() for r in readings]
        tmp = self.path.with_suffix(self.path.suffix + ".tmp")
        with tmp.open("w", encoding="utf-8") as fh:
            json.dump(payload, fh, indent=2, ensure_ascii=False)
        tmp.replace(self.path)


def load_historical_csv(path: str | Path) -> pd.DataFrame:
    """Read the historical telemetry CSV with pyarrow backend.

    Returns an empty DataFrame with the right columns if the file is missing.
    """
    csv_path = Path(path)
    columns = [
        "vessel_id",
        "timestamp",
        "speed_knots",
        "draft_m",
        "heading_deg",
        "fuel_rate_lph",
    ]
    if not csv_path.exists():
        logger.warning("Historical CSV not found: %s", csv_path)
        return pd.DataFrame(columns=columns)
    try:
        df = pd.read_csv(csv_path, dtype_backend="pyarrow")
    except (OSError, pd.errors.ParserError) as exc:
        logger.error("Could not read historical CSV %s: %s", csv_path, exc)
        return pd.DataFrame(columns=columns)
    logger.info("Loaded %d historical rows from %s", len(df), csv_path)
    return df
