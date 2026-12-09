"""Configuration loading + WKT regex parsing (Flavour 1 - single string).

Single-string WKT parser using a compiled `re` pattern with named capture groups.
No `.split()`, `.replace()`, or string slicing - per the assignment requirements.
"""

from __future__ import annotations

import json
import logging
import re
from pathlib import Path
from typing import Any

from poseidon.vessel import VesselInfo

logger = logging.getLogger(__name__)


# Flavour 1: single-string WKT parsing.
# Named capture groups, case-insensitive, tolerant of whitespace variations.
WKT_POINT_PATTERN: re.Pattern[str] = re.compile(
    r"POINT\s*\(\s*(?P<lon>-?\d+\.?\d*)\s+(?P<lat>-?\d+\.?\d*)\s*\)",
    re.IGNORECASE,
)


def parse_point(wkt: str) -> tuple[float, float]:
    """Parse a single WKT POINT string into a (lon, lat) tuple.

    Raises:
        ValueError: if the WKT is malformed or out of valid coordinate range.
    """
    if not isinstance(wkt, str):
        raise ValueError(f"WKT must be a string, got {type(wkt).__name__}")
    match = WKT_POINT_PATTERN.fullmatch(wkt.strip())
    if match is None:
        raise ValueError(f"Invalid WKT: {wkt!r}")
    lon = float(match["lon"])
    lat = float(match["lat"])
    if not (-180.0 <= lon <= 180.0):
        raise ValueError(f"Longitude out of range: {lon}")
    if not (-90.0 <= lat <= 90.0):
        raise ValueError(f"Latitude out of range: {lat}")
    return lon, lat


def load_server_config(path: str | Path) -> dict[str, Any]:
    """Load the server configuration JSON file."""
    config_path = Path(path)
    if not config_path.exists():
        raise FileNotFoundError(f"Server config not found: {config_path}")
    with config_path.open("r", encoding="utf-8") as fh:
        config: dict[str, Any] = json.load(fh)
    return config


def load_vessels(path: str | Path) -> list[VesselInfo]:
    """Load the vessel whitelist.

    Each vessel's WKT location is parsed with the compiled regex.
    Vessels with invalid WKT are logged and discarded - we do NOT crash.
    """
    vessels_path = Path(path)
    if not vessels_path.exists():
        raise FileNotFoundError(f"Vessels file not found: {vessels_path}")

    with vessels_path.open("r", encoding="utf-8") as fh:
        raw = json.load(fh)

    if not isinstance(raw, list):
        raise ValueError("vessels.json must contain a JSON array")

    vessels: list[VesselInfo] = []
    for entry in raw:
        try:
            vid = str(entry["id"])
            location = str(entry["location"])
            metadata = dict(entry.get("metadata", {}))
            lon, lat = parse_point(location)
        except (KeyError, ValueError, TypeError) as exc:
            logger.warning("Discarding invalid vessel entry %r: %s", entry, exc)
            continue
        vessels.append(
            VesselInfo(
                id=vid,
                location=location,
                longitude=lon,
                latitude=lat,
                metadata=metadata,
            )
        )
    logger.info("Loaded %d vessels from %s", len(vessels), vessels_path)
    return vessels
