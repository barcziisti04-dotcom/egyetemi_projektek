"""Tests for the DataCleaner."""

from __future__ import annotations

import pandas as pd
import pytest

from poseidon.data_cleaning import DataCleaner


def _frame() -> pd.DataFrame:
    return pd.DataFrame(
        [
            # Valid row
            {
                "vessel_id": "v1",
                "timestamp": "2025-01-01T00:00:00+00:00",
                "speed_knots": 10.0,
                "draft_m": 8.0,
                "heading_deg": 90.0,
                "fuel_rate_lph": 200.0,
            },
            # Missing vessel_id
            {
                "vessel_id": None,
                "timestamp": "2025-01-01T01:00:00+00:00",
                "speed_knots": 10.0,
                "draft_m": 8.0,
                "heading_deg": 90.0,
                "fuel_rate_lph": 200.0,
            },
            # Negative speed
            {
                "vessel_id": "v1",
                "timestamp": "2025-01-01T02:00:00+00:00",
                "speed_knots": -5.0,
                "draft_m": 8.0,
                "heading_deg": 90.0,
                "fuel_rate_lph": 200.0,
            },
            # AIS glitch (speed > 50)
            {
                "vessel_id": "v1",
                "timestamp": "2025-01-01T03:00:00+00:00",
                "speed_knots": 99.0,
                "draft_m": 8.0,
                "heading_deg": 90.0,
                "fuel_rate_lph": 200.0,
            },
            # Invalid heading
            {
                "vessel_id": "v1",
                "timestamp": "2025-01-01T04:00:00+00:00",
                "speed_knots": 10.0,
                "draft_m": 8.0,
                "heading_deg": 400.0,
                "fuel_rate_lph": 200.0,
            },
        ]
    )


def test_clean_historical_batch_filters_correctly() -> None:
    cleaned = DataCleaner.clean_historical_batch(_frame())
    assert len(cleaned) == 1
    assert cleaned.iloc[0]["vessel_id"] == "v1"
    assert pd.api.types.is_datetime64_any_dtype(cleaned["timestamp"])


def test_clean_historical_batch_empty_input() -> None:
    out = DataCleaner.clean_historical_batch(pd.DataFrame())
    assert out.empty


def test_validate_report_accepts_good_payload() -> None:
    ok, errors = DataCleaner.validate_report(
        {"speed_knots": 12.5, "draft_m": 8.0, "heading_deg": 180.0, "fuel_rate_lph": 100}
    )
    assert ok
    assert errors == []


def test_validate_report_rejects_negative_speed() -> None:
    ok, errors = DataCleaner.validate_report({"speed_knots": -1.0})
    assert not ok
    assert any("speed_knots" in e for e in errors)


def test_validate_report_rejects_unrealistic_speed() -> None:
    ok, errors = DataCleaner.validate_report({"speed_knots": 99.0})
    assert not ok


def test_validate_report_rejects_bad_type() -> None:
    ok, errors = DataCleaner.validate_report({"speed_knots": "fast"})
    assert not ok


def test_parse_wkt_column_vectorised() -> None:
    series = pd.Series(
        ["POINT(4.0 51.0)", "POINT(-3.5 40.5)", "garbage", None]
    )
    coords = DataCleaner.parse_wkt_column(series)
    assert coords.loc[0, "lon"] == pytest.approx(4.0)
    assert coords.loc[1, "lat"] == pytest.approx(40.5)
    assert pd.isna(coords.loc[2, "lon"])
    assert pd.isna(coords.loc[3, "lon"])


def test_categorise_by_speed() -> None:
    df = pd.DataFrame({"speed_knots": [5.0, 12.0, 18.0, 25.0]})
    thresholds = {
        "speed_safe": 10.0,
        "speed_moderate": 15.0,
        "speed_danger": 22.0,
    }
    out = DataCleaner.categorise_by_speed(df, thresholds)
    assert list(out["risk_band"]) == ["Safe", "Moderate", "Unsafe", "Danger"]


def test_distribution_by_flag() -> None:
    df = pd.DataFrame(
        [
            {
                "vessel_id": "v1",
                "timestamp": pd.Timestamp("2025-02-15", tz="UTC"),
                "speed_knots": 5.0,
            },
            {
                "vessel_id": "v1",
                "timestamp": pd.Timestamp("2025-02-15", tz="UTC"),
                "speed_knots": 20.0,
            },
            {
                "vessel_id": "v2",
                "timestamp": pd.Timestamp("2025-02-15", tz="UTC"),
                "speed_knots": 25.0,
            },
        ]
    )
    meta = pd.DataFrame(
        [
            {"vessel_id": "v1", "flag_state": "Netherlands"},
            {"vessel_id": "v2", "flag_state": "Germany"},
        ]
    ).set_index("vessel_id")
    thresholds = {
        "speed_safe": 10.0,
        "speed_moderate": 15.0,
        "speed_danger": 22.0,
    }
    out = DataCleaner.distribution_by_flag(
        df=df, thresholds=thresholds, year=2025, month=2, vessel_meta=meta
    )
    # Both Netherlands rows together should sum to 100.
    nl_total = out.loc[out["flag_state"] == "Netherlands", "percentage"].sum()
    assert nl_total == pytest.approx(100.0)
    de_total = out.loc[out["flag_state"] == "Germany", "percentage"].sum()
    assert de_total == pytest.approx(100.0)


def test_distribution_by_flag_empty_for_unknown_month() -> None:
    df = pd.DataFrame(
        [
            {
                "vessel_id": "v1",
                "timestamp": pd.Timestamp("2025-02-15", tz="UTC"),
                "speed_knots": 5.0,
            }
        ]
    )
    meta = pd.DataFrame(
        [{"vessel_id": "v1", "flag_state": "Netherlands"}]
    ).set_index("vessel_id")
    out = DataCleaner.distribution_by_flag(
        df=df, thresholds={"speed_safe": 10, "speed_moderate": 15, "speed_danger": 22},
        year=2030, month=7, vessel_meta=meta,
    )
    assert out.empty
