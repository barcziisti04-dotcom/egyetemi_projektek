"""Generate one year of hourly synthetic AIS telemetry.

Produces 15 vessels x 365 x 24 = 131_400 rows of telemetry into
`data/historical_readings.csv`.

Usage:
    uv run python data_generator.py
"""

from __future__ import annotations

import json
import math
import random
from pathlib import Path

import numpy as np
import pandas as pd


def main() -> None:
    rng = np.random.default_rng(seed=42)

    repo_root = Path(__file__).parent
    vessels_path = repo_root / "config" / "vessels.json"
    out_path = repo_root / "data" / "historical_readings.csv"
    out_path.parent.mkdir(parents=True, exist_ok=True)

    with vessels_path.open("r", encoding="utf-8") as fh:
        vessels = json.load(fh)

    timestamps = pd.date_range(
        start="2025-01-01T00:00:00Z",
        end="2025-12-31T23:00:00Z",
        freq="h",
        tz="UTC",
    )
    n_hours = len(timestamps)

    frames: list[pd.DataFrame] = []

    for vessel in vessels:
        vid = vessel["id"]
        vessel_class = vessel["metadata"].get("vessel_class", "container")

        # Class-dependent profile
        base_speed = {
            "container": 14.0,
            "tanker": 11.0,
            "bulk_carrier": 12.0,
            "ro_ro": 16.0,
        }.get(vessel_class, 12.0)
        base_draft = {
            "container": 9.0,
            "tanker": 11.0,
            "bulk_carrier": 10.0,
            "ro_ro": 6.0,
        }.get(vessel_class, 8.0)
        base_fuel = base_speed * 25.0

        # Daily sinusoid + weekly trend + Gaussian noise
        hours = np.arange(n_hours)
        daily = np.sin(2 * math.pi * hours / 24.0)
        weekly = np.sin(2 * math.pi * hours / (24.0 * 7.0))

        speed = (
            base_speed
            + 4.0 * daily
            + 2.0 * weekly
            + rng.normal(0.0, 2.0, size=n_hours)
        )
        speed = np.clip(speed, 0.0, 30.0)

        draft = base_draft + 1.0 * weekly + rng.normal(0.0, 0.4, size=n_hours)
        draft = np.clip(draft, 1.0, 15.0)

        heading = (rng.uniform(0.0, 360.0, size=n_hours)).round(1)

        fuel = base_fuel * (0.6 + 0.05 * speed) + rng.normal(0.0, 10.0, size=n_hours)
        fuel = np.clip(fuel, 0.0, 1500.0)

        # Inject a few AIS glitches (~0.05% of rows) to exercise cleaning.
        n_glitch = max(5, int(0.0005 * n_hours))
        glitch_idx = rng.choice(n_hours, size=n_glitch, replace=False)
        speed_glitched = speed.copy()
        speed_glitched[glitch_idx] = 99.0  # AIS glitch >50

        frames.append(
            pd.DataFrame(
                {
                    "vessel_id": vid,
                    "timestamp": timestamps,
                    "speed_knots": speed_glitched.round(2),
                    "draft_m": draft.round(2),
                    "heading_deg": heading,
                    "fuel_rate_lph": fuel.round(1),
                }
            )
        )

    df = pd.concat(frames, ignore_index=True)
    df.to_csv(out_path, index=False)
    print(f"Wrote {len(df):,} rows to {out_path}")


if __name__ == "__main__":
    random.seed(42)
    main()
