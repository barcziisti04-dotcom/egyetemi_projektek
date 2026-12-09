"""Shared pytest fixtures for Project Poseidon tests."""

from __future__ import annotations

from collections.abc import Iterator
from pathlib import Path

import pytest
from fastapi.testclient import TestClient

from poseidon.dependencies import (
    get_vessel_manager,
    initialise_services,
    reset_services,
)
from poseidon.main import app
from poseidon.vessel_manager import VesselManager


@pytest.fixture
def test_manager(tmp_path: Path) -> VesselManager:
    return VesselManager.for_tests(tmp_path)


@pytest.fixture
def client(test_manager: VesselManager) -> Iterator[TestClient]:
    """TestClient with dependency_overrides - Lecture 8 pattern."""
    # Install for both the override AND the module-level singleton path so the
    # lifespan handler does not raise about missing config files.
    initialise_services(test_manager)
    app.dependency_overrides[get_vessel_manager] = lambda: test_manager
    with TestClient(app) as test_client:
        yield test_client
    app.dependency_overrides.clear()
    reset_services()
