"""Domain models for Project Poseidon.

Plain Python classes - no Pydantic, no validation inside.
Validation happens at the API boundary (DTOs) and in pandas cleaning.
"""

from __future__ import annotations

from datetime import datetime


class VesselReading:
    """Raw telemetry report. Stored as-is, validated only by pandas later."""

    def __init__(
        self,
        vessel_id: str,
        readings: dict[str, float],
        timestamp: datetime,
    ) -> None:
        self.vessel_id = vessel_id
        self.readings = readings
        self.timestamp = timestamp

    def to_dict(self) -> dict[str, object]:
        """Serialize to a JSON-friendly dict."""
        return {
            "vessel_id": self.vessel_id,
            "readings": dict(self.readings),
            "timestamp": self.timestamp.isoformat(),
        }

    @classmethod
    def from_dict(cls, data: dict[str, object]) -> VesselReading:
        """Deserialize from a JSON-decoded dict."""
        vessel_id = str(data["vessel_id"])
        readings = dict(data["readings"])  # type: ignore[arg-type]
        ts_raw = data["timestamp"]
        if isinstance(ts_raw, datetime):
            timestamp = ts_raw
        else:
            timestamp = datetime.fromisoformat(str(ts_raw))
        return cls(vessel_id=vessel_id, readings=readings, timestamp=timestamp)


class VesselInfo:
    """Static vessel metadata + last known state."""

    def __init__(
        self,
        id: str,
        location: str,
        longitude: float,
        latitude: float,
        metadata: dict[str, str],
        last_reading: dict[str, float] | None = None,
        last_update: datetime | None = None,
    ) -> None:
        self.id = id
        self.location = location  # original WKT POINT string
        self.longitude = longitude
        self.latitude = latitude
        self.metadata = metadata
        self.last_reading = last_reading
        self.last_update = last_update

    def to_dict(self) -> dict[str, object]:
        return {
            "id": self.id,
            "location": self.location,
            "longitude": self.longitude,
            "latitude": self.latitude,
            "metadata": dict(self.metadata),
            "last_reading": dict(self.last_reading) if self.last_reading else None,
            "last_update": self.last_update.isoformat() if self.last_update else None,
        }
