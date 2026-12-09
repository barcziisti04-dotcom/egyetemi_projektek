"""Data cleaning and batch WKT parsing using vectorised pandas operations.

Includes:
- WKT batch parsing (Flavour 2) via str.extract with named groups.
- Historical CSV cleaning (vectorised - no per-row Python loops).
- Shallow ingest-time validation.
- Risk-band categorisation.
- Distribution aggregation for endpoint E.
"""

from __future__ import annotations

import logging

import pandas as pd

logger = logging.getLogger(__name__)


# Flavour 2: vectorised WKT pattern (used by parse_wkt_column).
WKT_COLUMN_PATTERN: str = (
    r"POINT\s*\(\s*(?P<lon>-?\d+\.?\d*)\s+(?P<lat>-?\d+\.?\d*)\s*\)"
)


class DataCleaner:
    """Static utilities for validating reports and cleaning historical data."""

    @staticmethod
    def validate_report(readings: dict[str, float]) -> tuple[bool, list[str]]:
        """Shallow check on an incoming reading dict.

        Returns (is_valid, list_of_errors).
        This is used before constructing the domain model; it does not raise.
        """
        errors: list[str] = []
        if not isinstance(readings, dict):
            return False, ["readings must be a dict"]

        # Numeric type check
        for key, value in readings.items():
            if not isinstance(value, (int, float)):
                errors.append(f"{key} must be numeric, got {type(value).__name__}")

        # Range checks for known fields
        if "speed_knots" in readings:
            sk = readings["speed_knots"]
            if isinstance(sk, (int, float)):
                if sk < 0:
                    errors.append("speed_knots cannot be negative")
                elif sk > 50:
                    errors.append("speed_knots exceeds plausible limit (50)")
        if "draft_m" in readings:
            dm = readings["draft_m"]
            if isinstance(dm, (int, float)) and dm < 0:
                errors.append("draft_m cannot be negative")
        if "heading_deg" in readings:
            hd = readings["heading_deg"]
            if isinstance(hd, (int, float)) and not (0 <= hd < 360):
                errors.append("heading_deg must be in [0, 360)")
        if "fuel_rate_lph" in readings:
            fr = readings["fuel_rate_lph"]
            if isinstance(fr, (int, float)) and fr < 0:
                errors.append("fuel_rate_lph cannot be negative")

        return len(errors) == 0, errors

    @staticmethod
    def clean_historical_batch(df: pd.DataFrame) -> pd.DataFrame:
        """Clean the full historical telemetry frame using vectorised pandas only."""
        if df.empty:
            return df

        initial = len(df)

        # Drop rows missing vessel_id or timestamp
        out = df.dropna(subset=["vessel_id", "timestamp"]).copy()

        # Parse timestamps once, in UTC
        out["timestamp"] = pd.to_datetime(out["timestamp"], utc=True, errors="coerce")
        out = out.dropna(subset=["timestamp"])

        # Numeric filters
        out = out.loc[out["speed_knots"] >= 0]
        out = out.loc[out["draft_m"] >= 0]
        out = out.loc[out["fuel_rate_lph"] >= 0]

        # Remove AIS glitches: speed_knots > 50
        out = out.loc[out["speed_knots"] <= 50]

        # Clamp / drop invalid heading_deg
        out = out.loc[(out["heading_deg"] >= 0) & (out["heading_deg"] < 360)]

        kept = len(out)
        dropped = initial - kept
        pct = (dropped / initial * 100.0) if initial else 0.0
        logger.info(
            "Cleaned historical batch: kept %d / %d rows (dropped %d, %.2f%%)",
            kept,
            initial,
            dropped,
            pct,
        )

        return out.reset_index(drop=True)

    @staticmethod
    def parse_wkt_column(series: pd.Series) -> pd.DataFrame:
        """Vectorised WKT parsing - Flavour 2 (Lecture 9 pattern)."""
        coords = series.str.extract(WKT_COLUMN_PATTERN)
        # Convert to floats; invalid rows will end up as NaN
        coords["lon"] = pd.to_numeric(coords["lon"], errors="coerce")
        coords["lat"] = pd.to_numeric(coords["lat"], errors="coerce")
        return coords

    @staticmethod
    def categorise_by_speed(
        df: pd.DataFrame, thresholds: dict[str, float]
    ) -> pd.DataFrame:
        """Add a `risk_band` column to df based on speed_knots thresholds."""
        if df.empty:
            out = df.copy()
            out["risk_band"] = pd.Series([], dtype="object")
            return out

        safe = float(thresholds["speed_safe"])
        moderate = float(thresholds["speed_moderate"])
        danger = float(thresholds["speed_danger"])

        # Use pd.cut for vectorised binning.
        bins = [-float("inf"), safe, moderate, danger, float("inf")]
        labels = ["Safe", "Moderate", "Unsafe", "Danger"]
        out = df.copy()
        out["risk_band"] = pd.cut(
            out["speed_knots"], bins=bins, labels=labels, right=True
        )
        return out

    @staticmethod
    def distribution_by_flag(
        df: pd.DataFrame,
        thresholds: dict[str, float],
        year: int,
        month: int,
        vessel_meta: pd.DataFrame,
    ) -> pd.DataFrame:
        """Aggregate the historical frame to a tidy distribution table.

        Args:
            df: cleaned historical frame with vessel_id, timestamp, speed_knots.
            thresholds: from config.
            year, month: filter window.
            vessel_meta: DataFrame indexed by vessel_id with a `flag_state` column.

        Returns a tidy DataFrame with columns: flag_state, risk_band, percentage.
        """
        if df.empty:
            return pd.DataFrame(
                columns=["flag_state", "risk_band", "percentage"]
            )

        mask = (df["timestamp"].dt.year == year) & (df["timestamp"].dt.month == month)
        window = df.loc[mask]

        if window.empty:
            return pd.DataFrame(
                columns=["flag_state", "risk_band", "percentage"]
            )

        categorised = DataCleaner.categorise_by_speed(window, thresholds)

        # Merge in vessel metadata to obtain flag_state.
        merged = categorised.merge(
            vessel_meta[["flag_state"]],
            left_on="vessel_id",
            right_index=True,
            how="left",
        )

        # Drop rows whose vessel isn't known.
        merged = merged.dropna(subset=["flag_state"])
        if merged.empty:
            return pd.DataFrame(
                columns=["flag_state", "risk_band", "percentage"]
            )

        # Count per (flag_state, risk_band) using named aggregation.
        counts = (
            merged.groupby(["flag_state", "risk_band"], observed=True)
            .agg(reports=("vessel_id", "size"))
            .reset_index()
        )

        # Convert to percentages within each flag_state.
        totals = counts.groupby("flag_state")["reports"].transform("sum")
        counts["percentage"] = (counts["reports"] / totals * 100.0).round(2)

        return counts[["flag_state", "risk_band", "percentage"]]
