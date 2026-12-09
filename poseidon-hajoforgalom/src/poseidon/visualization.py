"""Real-time map visualisation using the modern Plotly MapLibre API (Lecture 10)."""

from __future__ import annotations

from typing import Any

import pandas as pd
import plotly.express as px
import plotly.graph_objects as go

from poseidon.vessel import VesselInfo

# Consistent palette - mirrored across map and distribution chart.
RISK_COLORS: dict[str, str] = {
    "Safe": "#2ecc71",      # green
    "Moderate": "#f1c40f",  # yellow
    "Unsafe": "#e67e22",    # orange
    "Danger": "#e74c3c",    # red
    "No data": "#2c3e50",   # near-black
}

RISK_ORDER: list[str] = ["Safe", "Moderate", "Unsafe", "Danger", "No data"]


def classify_speed(speed: float | None, thresholds: dict[str, float]) -> str:
    if speed is None:
        return "No data"
    if speed <= thresholds["speed_safe"]:
        return "Safe"
    if speed <= thresholds["speed_moderate"]:
        return "Moderate"
    if speed <= thresholds["speed_danger"]:
        return "Unsafe"
    return "Danger"


def build_map_dataframe(
    vessels: list[VesselInfo], thresholds: dict[str, float]
) -> pd.DataFrame:
    """Build a DataFrame of vessel positions + their latest reading state."""
    rows: list[dict[str, Any]] = []
    for v in vessels:
        last = v.last_reading or {}
        speed = last.get("speed_knots")
        rows.append(
            {
                "vessel_id": v.id,
                "longitude": v.longitude,
                "latitude": v.latitude,
                "vessel_class": v.metadata.get("vessel_class", "unknown"),
                "home_port": v.metadata.get("home_port", "unknown"),
                "flag_state": v.metadata.get("flag_state", "unknown"),
                "speed_knots": speed if speed is not None else float("nan"),
                "heading_deg": last.get("heading_deg", float("nan")),
                "draft_m": last.get("draft_m", float("nan")),
                "fuel_rate_lph": last.get("fuel_rate_lph", float("nan")),
                "risk_band": classify_speed(
                    speed if isinstance(speed, (int, float)) else None, thresholds
                ),
            }
        )
    return pd.DataFrame(rows)


def create_map_figure(
    vessels: list[VesselInfo],
    thresholds: dict[str, float],
    map_config: dict[str, Any],
) -> go.Figure:
    """Create the interactive Plotly map using px.scatter_map (MapLibre)."""
    df = build_map_dataframe(vessels, thresholds)

    fig = px.scatter_map(
        df,
        lat="latitude",
        lon="longitude",
        color="risk_band",
        color_discrete_map=RISK_COLORS,
        category_orders={"risk_band": RISK_ORDER},
        hover_name="vessel_id",
        hover_data={
            "vessel_class": True,
            "home_port": True,
            "flag_state": True,
            "speed_knots": ":.2f",
            "heading_deg": ":.0f",
            "draft_m": ":.2f",
            "longitude": False,
            "latitude": False,
            "risk_band": False,
        },
        zoom=map_config.get("default_zoom", 5),
        map_style=map_config.get("map_style", "carto-positron"),
        center=map_config.get("center", {"lat": 54.5, "lon": 8.5}),
        title="Project Poseidon - Real-Time Vessel Map",
    )
    fig.update_layout(
        margin={"r": 0, "t": 40, "l": 0, "b": 0},
        legend={"title": "Risk band"},
    )
    return fig


def render_map_html(
    vessels: list[VesselInfo],
    thresholds: dict[str, float],
    map_config: dict[str, Any],
) -> str:
    fig = create_map_figure(vessels, thresholds, map_config)
    return fig.to_html(include_plotlyjs="cdn", full_html=True)
