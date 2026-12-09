"""Dependency-injection providers for FastAPI."""

from __future__ import annotations

from typing import Annotated

from fastapi import Depends

from poseidon.vessel_manager import VesselManager

_vessel_manager: VesselManager | None = None


def initialise_services(manager: VesselManager) -> None:
    """Install the module-level singleton (called by lifespan)."""
    global _vessel_manager
    _vessel_manager = manager


def reset_services() -> None:
    """Tear down the module-level singleton (called by lifespan)."""
    global _vessel_manager
    _vessel_manager = None


def get_vessel_manager() -> VesselManager:
    if _vessel_manager is None:
        msg = "VesselManager not initialised"
        raise RuntimeError(msg)
    return _vessel_manager


VesselManagerDep = Annotated[VesselManager, Depends(get_vessel_manager)]
