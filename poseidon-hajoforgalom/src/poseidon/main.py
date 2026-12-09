"""FastAPI application entry point for Project Poseidon."""

from __future__ import annotations

import logging
import os
from contextlib import asynccontextmanager
from datetime import datetime, timezone
from pathlib import Path
from typing import Annotated, AsyncIterator

from fastapi import FastAPI, HTTPException, Path as PathParam
from fastapi.responses import HTMLResponse

from poseidon.dependencies import (
    VesselManagerDep,
    get_vessel_manager,
    initialise_services,
    reset_services,
)
from poseidon.models import (
    IngestRequest,
    IngestResponse,
    StatusResponse,
)
from poseidon.temporal_visualization import (
    render_distribution_html,
    render_time_series_html,
)
from poseidon.vessel_manager import (
    InvalidReportError,
    UnauthorizedVesselError,
    VesselManager,
)
from poseidon.visualization import render_map_html

logger = logging.getLogger(__name__)


def _default_config_paths() -> tuple[Path, Path, Path]:
    """Resolve config paths relative to the project root."""
    root = Path(os.environ.get("POSEIDON_ROOT", Path.cwd()))
    return (
        root / "config" / "server_config.json",
        root / "config" / "vessels.json",
        root,
    )


@asynccontextmanager
async def lifespan(app: FastAPI) -> AsyncIterator[None]:
    """Modern FastAPI lifespan handler - replaces @app.on_event."""
    logging.basicConfig(
        level=logging.INFO,
        format="%(asctime)s %(levelname)s %(name)s %(message)s",
    )
    config_path, vessels_path, base_dir = _default_config_paths()
    try:
        manager = VesselManager.from_config_files(
            server_config_path=config_path,
            vessels_path=vessels_path,
            base_dir=base_dir,
        )
        initialise_services(manager)
        logger.info(
            "Poseidon started: %d vessels, %d historical rows",
            len(manager.vessels),
            len(manager.historical),
        )
    except FileNotFoundError as exc:
        logger.warning(
            "Could not initialise from config files (%s) - "
            "tests / dependency_overrides expected to populate state",
            exc,
        )
    yield
    reset_services()
    logger.info("Poseidon shut down")


app = FastAPI(
    title="Project Poseidon",
    version="1.0.0",
    description=(
        "Maritime Vessel Traffic Monitor for the North Sea and the Baltic."
    ),
    lifespan=lifespan,
)


# ----- A. POST /report -----


@app.post("/report", response_model=IngestResponse)
def report(request: IngestRequest, manager: VesselManagerDep) -> IngestResponse:
    """Telemetry ingestion endpoint."""
    try:
        reading = manager.ingest_report(request.vessel_id, request.readings)
    except UnauthorizedVesselError as exc:
        raise HTTPException(status_code=403, detail=str(exc)) from exc
    except InvalidReportError as exc:
        raise HTTPException(status_code=422, detail=str(exc)) from exc
    return IngestResponse(
        status="ok",
        message="Report accepted",
        vessel_id=reading.vessel_id,
        timestamp=reading.timestamp,
    )


# ----- B. GET /map -----


@app.get("/map", response_class=HTMLResponse)
def map_view(manager: VesselManagerDep) -> HTMLResponse:
    """Interactive Plotly map of the fleet."""
    html = render_map_html(
        manager.list_vessels(),
        manager.config["thresholds"],
        manager.config.get("map_config", {}),
    )
    return HTMLResponse(content=html)


# ----- C. GET /status -----


@app.get("/status", response_model=StatusResponse)
def status(manager: VesselManagerDep) -> StatusResponse:
    """System health endpoint."""
    payload = manager.status()
    return StatusResponse(**payload)


# ----- D. GET /history/{vessel_id} -----


@app.get("/history/{vessel_id}", response_class=HTMLResponse)
def history(
    vessel_id: Annotated[str, PathParam(min_length=1)],
    manager: VesselManagerDep,
) -> HTMLResponse:
    """Time-series chart for a single vessel."""
    if manager.get_vessel(vessel_id) is None:
        raise HTTPException(status_code=404, detail=f"Vessel {vessel_id!r} not found")
    df = manager.history_for_vessel(vessel_id)
    if df.empty:
        raise HTTPException(
            status_code=404,
            detail=f"No historical data for vessel {vessel_id!r}",
        )
    html = render_time_series_html(df, vessel_id)
    return HTMLResponse(content=html)


# ----- E. GET /distribution/{year}/{month} -----


@app.get("/distribution/{year}/{month}", response_class=HTMLResponse)
def distribution(
    year: Annotated[int, PathParam()],
    month: Annotated[int, PathParam()],
    manager: VesselManagerDep,
) -> HTMLResponse:
    """100%-stacked bar chart of risk bands per flag state.

    Per the assignment spec, invalid month values (0, 13, ...) return
    400 Bad Request rather than the FastAPI-default 422. We do the range
    check manually so we can raise an HTTPException with status_code=400.
    Non-integer path segments (e.g. /distribution/2025/abc) still produce
    a 422 from Pydantic - those are malformed requests, not bad months.
    """
    if not 1 <= month <= 12:
        raise HTTPException(
            status_code=400,
            detail=f"Invalid month: {month} (must be 1-12)",
        )
    if not 2000 <= year <= 2100:
        raise HTTPException(
            status_code=400,
            detail=f"Invalid year: {year} (must be 2000-2100)",
        )
    try:
        html = render_distribution_html(
            df=manager.historical,
            thresholds=manager.config["thresholds"],
            year=year,
            month=month,
            vessel_meta=manager.vessel_metadata_frame(),
        )
    except ValueError as exc:
        raise HTTPException(status_code=404, detail=str(exc)) from exc
    return HTMLResponse(content=html)


# ----- F. GET / -----


_INDEX_HTML = """\
<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<title>Project Poseidon</title>
<style>
  body {{ font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI',
         Roboto, sans-serif; max-width: 720px; margin: 4em auto; padding: 0 1em;
         color: #2c3e50; }}
  h1 {{ color: #1a5276; }}
  a {{ color: #2874a6; }}
  li {{ margin: 0.3em 0; }}
</style>
</head>
<body>
  <h1>Project Poseidon</h1>
  <p>Maritime Vessel Traffic Monitor &mdash; North Sea &amp; Baltic.</p>
  <h2>Endpoints</h2>
  <ul>
    <li><a href="/map">/map</a> &mdash; real-time interactive map</li>
    <li><a href="/status">/status</a> &mdash; system health (JSON)</li>
    <li><a href="/history/{example_vessel}">/history/{{vessel_id}}</a> &mdash; time series for a vessel</li>
    <li><a href="/distribution/2025/2">/distribution/{{year}}/{{month}}</a> &mdash; risk-band distribution</li>
    <li><a href="/docs">/docs</a> &mdash; OpenAPI / Swagger UI</li>
  </ul>
  <p><code>POST /report</code> ingests telemetry &mdash; see <a href="/docs">/docs</a>.</p>
</body>
</html>
"""


@app.get("/", response_class=HTMLResponse)
def index(manager: VesselManagerDep) -> HTMLResponse:
    """Welcome page with navigation links."""
    vessels = manager.list_vessels()
    example = vessels[0].id if vessels else "vessel_rotterdam_001"
    return HTMLResponse(content=_INDEX_HTML.format(example_vessel=example))


# Re-export so test code can import it cleanly:
__all__ = ["app", "get_vessel_manager", "lifespan"]


# Silence unused-import warnings for symbols imported only to be re-exported.
_ = datetime, timezone, get_vessel_manager
