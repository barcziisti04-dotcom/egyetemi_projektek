"""Tests for the Pydantic DTOs."""

from __future__ import annotations

from datetime import datetime, timezone

import pytest
from pydantic import ValidationError

from poseidon.models import (
    IngestRequest,
    IngestResponse,
    StatusResponse,
    VesselInfoRead,
)
from poseidon.vessel import VesselInfo


def test_ingest_request_valid() -> None:
    req = IngestRequest(
        vessel_id="vessel_001",
        readings={"speed_knots": 12.5},
    )
    assert req.vessel_id == "vessel_001"
    assert req.readings["speed_knots"] == 12.5


def test_ingest_request_empty_vessel_id_rejected() -> None:
    with pytest.raises(ValidationError):
        IngestRequest(vessel_id="", readings={"speed_knots": 1.0})


def test_ingest_request_extra_field_rejected() -> None:
    with pytest.raises(ValidationError):
        IngestRequest.model_validate(
            {
                "vessel_id": "v1",
                "readings": {"speed_knots": 1.0},
                "extra": "boom",
            }
        )


def test_ingest_request_strict_rejects_string_for_float() -> None:
    with pytest.raises(ValidationError):
        IngestRequest.model_validate(
            {"vessel_id": "v1", "readings": {"speed_knots": "fast"}}
        )


def test_ingest_response_serialises() -> None:
    resp = IngestResponse(
        status="ok",
        message="ok",
        vessel_id="vessel_001",
        timestamp=datetime.now(timezone.utc),
    )
    dumped = resp.model_dump(mode="json")
    assert dumped["status"] == "ok"
    assert "timestamp" in dumped


def test_status_response_accepts_none() -> None:
    resp = StatusResponse(
        status="healthy",
        uptime_seconds=12.5,
        active_vessels=0,
        total_reports=0,
        last_update=None,
    )
    assert resp.last_update is None


def test_vessel_info_read_from_attributes() -> None:
    info = VesselInfo(
        id="v1",
        location="POINT(0 0)",
        longitude=0.0,
        latitude=0.0,
        metadata={"flag_state": "Netherlands"},
    )
    dto = VesselInfoRead.model_validate(info)
    assert dto.id == "v1"
    assert dto.metadata["flag_state"] == "Netherlands"
