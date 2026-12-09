"""Tests for the /distribution/{year}/{month} endpoint."""

from __future__ import annotations

from fastapi.testclient import TestClient


def test_distribution_returns_html(client: TestClient) -> None:
    # The test fixture generates data for February 2025.
    response = client.get("/distribution/2025/2")
    assert response.status_code == 200
    assert "text/html" in response.headers["content-type"]
    assert "plotly" in response.text.lower()


def test_distribution_404_for_empty_window(client: TestClient) -> None:
    response = client.get("/distribution/2099/12")
    assert response.status_code == 404


def test_distribution_invalid_month_zero(client: TestClient) -> None:
    import inspect, poseidon.main as m
    print("\n=== LOADED FROM:", inspect.getsourcefile(m))
    print("=== HAS 400:", "status_code=400" in inspect.getsource(m.distribution))
    response = client.get("/distribution/2025/0")
    assert response.status_code == 400


def test_distribution_invalid_month_13(client: TestClient) -> None:
    import inspect, poseidon.main as m
    print("\n=== LOADED FROM:", inspect.getsourcefile(m))
    print("=== HAS 400:", "status_code=400" in inspect.getsource(m.distribution))
    response = client.get("/distribution/2025/13")
    print("=== STATUS:", response.status_code)
    print("=== BODY:", response.text)
    assert response.status_code == 400
