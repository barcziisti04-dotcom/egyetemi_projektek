"""Temporal visualisations: time-series with range slider + 100% stacked bar chart."""

from __future__ import annotations

import pandas as pd
import plotly.express as px
import plotly.graph_objects as go
from plotly.subplots import make_subplots

from poseidon.data_cleaning import DataCleaner
from poseidon.visualization import RISK_COLORS, RISK_ORDER

TRACE_COLORS: dict[str, str] = {
    "speed_knots": "#1f77b4",
    "draft_m": "#2ca02c",
    "heading_deg": "#ff7f0e",
    "fuel_rate_lph": "#9467bd",
}


def create_time_series(df: pd.DataFrame, vessel_id: str) -> go.Figure:
    """Time-series with 4 stacked subplots, shared x-axis and range slider."""
    fig = make_subplots(
        rows=4,
        cols=1,
        shared_xaxes=True,
        vertical_spacing=0.04,
        subplot_titles=(
            "Speed (knots)",
            "Draft (m)",
            "Heading (deg)",
            "Fuel rate (l/h)",
        ),
    )
    columns = ["speed_knots", "draft_m", "heading_deg", "fuel_rate_lph"]
    for i, col in enumerate(columns, start=1):
        fig.add_trace(
            go.Scatter(
                x=df["timestamp"],
                y=df[col],
                name=col,
                mode="lines",
                line={"color": TRACE_COLORS[col]},
            ),
            row=i,
            col=1,
        )

    fig.update_layout(
        title=f"Telemetry history - {vessel_id}",
        hovermode="x unified",
        height=800,
        showlegend=False,
        margin={"r": 30, "t": 60, "l": 60, "b": 40},
    )

    # Range slider lives on the bottom subplot's shared x-axis.
    fig.update_xaxes(rangeslider_visible=True, row=4, col=1)
    return fig


def render_time_series_html(df: pd.DataFrame, vessel_id: str) -> str:
    fig = create_time_series(df, vessel_id)
    return fig.to_html(include_plotlyjs="cdn", full_html=True)


def create_distribution_chart(
    df: pd.DataFrame,
    thresholds: dict[str, float],
    year: int,
    month: int,
    vessel_meta: pd.DataFrame,
) -> go.Figure:
    """100%-stacked bar chart of risk-band shares per flag_state."""
    distribution = DataCleaner.distribution_by_flag(
        df=df,
        thresholds=thresholds,
        year=year,
        month=month,
        vessel_meta=vessel_meta,
    )

    if distribution.empty:
        raise ValueError(f"No data for {year}-{month:02d}")

    fig = px.bar(
        distribution,
        x="flag_state",
        y="percentage",
        color="risk_band",
        color_discrete_map=RISK_COLORS,
        category_orders={"risk_band": RISK_ORDER},
        text=distribution["percentage"].map(lambda p: f"{p:.1f}%"),
        title=f"Risk-band distribution by flag state - {year}-{month:02d}",
    )
    fig.update_layout(
        barmode="stack",
        yaxis={"range": [0, 100], "title": "Percentage (%)"},
        xaxis={"title": "Flag state"},
        legend={"title": "Risk band"},
        margin={"r": 30, "t": 60, "l": 60, "b": 60},
    )
    fig.update_traces(textposition="inside", insidetextanchor="middle")
    return fig


def render_distribution_html(
    df: pd.DataFrame,
    thresholds: dict[str, float],
    year: int,
    month: int,
    vessel_meta: pd.DataFrame,
) -> str:
    fig = create_distribution_chart(df, thresholds, year, month, vessel_meta)
    return fig.to_html(include_plotlyjs="cdn", full_html=True)
