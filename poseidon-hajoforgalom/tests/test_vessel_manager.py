"""Service-layer tests - pure Python, no FastAPI."""

from __future__ import annotations

from pathlib import Path

import pytest

from poseidon.vessel_manager import (
    InvalidReportError,
    UnauthorizedVesselError,
    VesselManager,
)


def test_ingest_valid_report(tmp_path: Path) -> None:
    mgr = VesselManager.for_tests(tmp_path)
    reading = mgr.ingest_report(
        "vessel_test_001",
        {"speed_knots": 12.0, "draft_m": 8.0, "heading_deg": 90.0, "fuel_rate_lph": 200.0},
    )
    assert reading.vessel_id == "vessel_test_001"
    assert mgr.total_reports == 1
    assert mgr.active_vessel_count() == 1
    assert mgr.last_update is not None


def test_ingest_unauthorised_vessel(tmp_path: Path) -> None:
    mgr = VesselManager.for_tests(tmp_path)
    with pytest.raises(UnauthorizedVesselError):
        mgr.ingest_report("vessel_does_not_exist", {"speed_knots": 1.0})


def test_ingest_invalid_report(tmp_path: Path) -> None:
    mgr = VesselManager.for_tests(tmp_path)
    with pytest.raises(InvalidReportError):
        mgr.ingest_report("vessel_test_001", {"speed_knots": -5.0})


def test_ingest_persists_to_disk(tmp_path: Path) -> None:
    mgr1 = VesselManager.for_tests(tmp_path)
    mgr1.ingest_report("vessel_test_001", {"speed_knots": 10.0})
    # New manager pointed at the same tmp_path should rehydrate.
    mgr2 = VesselManager.for_tests(tmp_path)
    assert mgr2.total_reports >= 1


def test_status_payload(tmp_path: Path) -> None:
    mgr = VesselManager.for_tests(tmp_path)
    payload = mgr.status()
    assert payload["status"] in {"healthy", "degraded"}
    assert payload["active_vessels"] == 0
    assert payload["total_reports"] == 0
    assert payload["last_update"] is None


def test_history_for_vessel(tmp_path: Path) -> None:
    mgr = VesselManager.for_tests(tmp_path)
    df = mgr.history_for_vessel("vessel_test_001")
    assert not df.empty
    assert (df["vessel_id"] == "vessel_test_001").all()


def test_history_for_unknown_vessel(tmp_path: Path) -> None:
    mgr = VesselManager.for_tests(tmp_path)
    df = mgr.history_for_vessel("nope")
    assert df.empty
