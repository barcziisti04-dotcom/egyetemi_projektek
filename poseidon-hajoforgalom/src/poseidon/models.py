"""Pydantic v2 DTOs (Data Transfer Objects) for the API boundary."""

from __future__ import annotations

from datetime import datetime

from pydantic import BaseModel, ConfigDict, Field


class IngestRequest(BaseModel):
    """Inbound telemetry request body."""

    model_config = ConfigDict(strict=True, extra="forbid")

    vessel_id: str = Field(..., min_length=1)
    readings: dict[str, float]


class IngestResponse(BaseModel):
    """Outbound response for /report."""

    status: str
    message: str
    vessel_id: str
    timestamp: datetime


class StatusResponse(BaseModel):
    """Outbound response for /status."""

    status: str
    uptime_seconds: float
    active_vessels: int
    total_reports: int
    last_update: datetime | None


class VesselInfoRead(BaseModel):
    """Read-DTO that pulls data from a VesselInfo domain object."""

    model_config = ConfigDict(from_attributes=True)

    id: str
    longitude: float
    latitude: float
    metadata: dict[str, str]
