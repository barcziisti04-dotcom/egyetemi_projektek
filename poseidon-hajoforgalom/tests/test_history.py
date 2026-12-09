"""Tests for the /history/{vessel_id} endpoint."""

from __future__ import annotations

from fastapi.testclient import TestClient


def test_history_returns_html_for_known_vessel(client: TestClient) -> None:
    response = client.get("/history/vessel_test_001")
    assert response.status_code == 200
    assert "text/html" in response.headers["content-type"]
    assert "plotly" in response.text.lower()
    # Range slider should be rendered as part of the figure config.
    assert "rangeslider" in response.text.lower()


def test_history_404_for_unknown_vessel(client: TestClient) -> None:
    response = client.get("/history/vessel_not_in_whitelist")
    assert response.status_code == 404


def test_history_empty_path_returns_405_or_404(client: TestClient) -> None:
    # Empty segment - FastAPI treats /history/ as a different route.
    response = client.get("/history/")
    assert response.status_code in {404, 405, 307}
