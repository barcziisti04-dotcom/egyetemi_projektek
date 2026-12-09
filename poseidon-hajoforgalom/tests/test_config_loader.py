"""Tests for the single-string WKT parser and config loader."""

from __future__ import annotations

import json
from pathlib import Path

import pytest

from poseidon.config_loader import (
    WKT_POINT_PATTERN,
    load_server_config,
    load_vessels,
    parse_point,
)


def test_parse_point_basic() -> None:
    lon, lat = parse_point("POINT(4.4792 51.9225)")
    assert lon == pytest.approx(4.4792)
    assert lat == pytest.approx(51.9225)


def test_parse_point_negative() -> None:
    lon, lat = parse_point("POINT(-3.7 40.5)")
    assert lon == pytest.approx(-3.7)
    assert lat == pytest.approx(40.5)


def test_parse_point_case_insensitive() -> None:
    lon, lat = parse_point("point( 1.0  2.0 )")
    assert (lon, lat) == (1.0, 2.0)


def test_parse_point_invalid_format_raises() -> None:
    with pytest.raises(ValueError):
        parse_point("not a wkt")


def test_parse_point_out_of_range_lon() -> None:
    with pytest.raises(ValueError):
        parse_point("POINT(181 0)")


def test_parse_point_out_of_range_lat() -> None:
    with pytest.raises(ValueError):
        parse_point("POINT(0 91)")


def test_pattern_uses_named_groups() -> None:
    match = WKT_POINT_PATTERN.fullmatch("POINT(1.0 2.0)")
    assert match is not None
    assert match["lon"] == "1.0"
    assert match["lat"] == "2.0"


def test_load_server_config(tmp_path: Path) -> None:
    cfg_path = tmp_path / "config.json"
    cfg_path.write_text(json.dumps({"port": 8080, "thresholds": {"speed_safe": 10}}))
    config = load_server_config(cfg_path)
    assert config["port"] == 8080


def test_load_vessels_drops_invalid(tmp_path: Path) -> None:
    vessels_path = tmp_path / "vessels.json"
    vessels_path.write_text(
        json.dumps(
            [
                {
                    "id": "vessel_ok",
                    "location": "POINT(4.0 51.0)",
                    "metadata": {"flag_state": "Netherlands"},
                },
                {
                    "id": "vessel_bad",
                    "location": "POINT(999 999)",
                    "metadata": {},
                },
                {
                    "id": "vessel_malformed",
                    "location": "garbage",
                    "metadata": {},
                },
            ]
        )
    )
    vessels = load_vessels(vessels_path)
    assert len(vessels) == 1
    assert vessels[0].id == "vessel_ok"


def test_load_vessels_missing_file_raises(tmp_path: Path) -> None:
    with pytest.raises(FileNotFoundError):
        load_vessels(tmp_path / "absent.json")
