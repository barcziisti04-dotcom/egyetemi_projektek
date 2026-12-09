"""Tests for the domain models in poseidon.vessel."""

from __future__ import annotations

from datetime import datetime, timezone

from poseidon.vessel import VesselInfo, VesselReading


def test_vessel_reading_round_trip() -> None:
    ts = datetime(2025, 6, 1, 12, 0, tzinfo=timezone.utc)
    r = VesselReading(
        vessel_id="vessel_001",
        readings={"speed_knots": 10.0, "draft_m": 8.0},
        timestamp=ts,
    )
    data = r.to_dict()
    restored = VesselReading.from_dict(data)
    assert restored.vessel_id == r.vessel_id
    assert restored.readings == r.readings
    assert restored.timestamp == r.timestamp


def test_vessel_info_serialises_with_none_state() -> None:
    info = VesselInfo(
        id="v1",
        location="POINT(0 0)",
        longitude=0.0,
        latitude=0.0,
        metadata={},
    )
    payload = info.to_dict()
    assert payload["last_reading"] is None
    assert payload["last_update"] is None


def test_vessel_info_serialises_with_state() -> None:
    ts = datetime(2025, 1, 1, tzinfo=timezone.utc)
    info = VesselInfo(
        id="v1",
        location="POINT(0 0)",
        longitude=0.0,
        latitude=0.0,
        metadata={"flag_state": "Denmark"},
        last_reading={"speed_knots": 14.0},
        last_update=ts,
    )
    payload = info.to_dict()
    assert payload["last_reading"] == {"speed_knots": 14.0}
    assert payload["last_update"] == ts.isoformat()
