"""End-to-end API tests via TestClient + dependency_overrides."""

from __future__ import annotations

from fastapi.testclient import TestClient


def test_index_endpoint(client: TestClient) -> None:
    response = client.get("/")
    assert response.status_code == 200
    assert "Poseidon" in response.text


def test_status_endpoint(client: TestClient) -> None:
    response = client.get("/status")
    assert response.status_code == 200
    payload = response.json()
    assert payload["status"] in {"healthy", "degraded"}
    assert "uptime_seconds" in payload


def test_report_endpoint_success(client: TestClient) -> None:
    response = client.post(
        "/report",
        json={
            "vessel_id": "vessel_test_001",
            "readings": {
                "speed_knots": 12.0,
                "draft_m": 8.0,
                "heading_deg": 90.0,
                "fuel_rate_lph": 200.0,
            },
        },
    )
    assert response.status_code == 200
    payload = response.json()
    assert payload["status"] == "ok"
    assert payload["vessel_id"] == "vessel_test_001"


def test_unauthorised_vessel_is_rejected(client: TestClient) -> None:
    response = client.post(
        "/report",
        json={
            "vessel_id": "vessel_not_in_whitelist",
            "readings": {"speed_knots": 5.0},
        },
    )
    assert response.status_code == 403


def test_invalid_report_returns_422(client: TestClient) -> None:
    # Empty vessel_id - DTO validation fails -> 422.
    response = client.post(
        "/report",
        json={"vessel_id": "", "readings": {"speed_knots": 1.0}},
    )
    assert response.status_code == 422


def test_extra_field_rejected(client: TestClient) -> None:
    response = client.post(
        "/report",
        json={
            "vessel_id": "vessel_test_001",
            "readings": {"speed_knots": 1.0},
            "extra": "boom",
        },
    )
    assert response.status_code == 422


def test_string_for_float_rejected(client: TestClient) -> None:
    response = client.post(
        "/report",
        json={"vessel_id": "vessel_test_001", "readings": {"speed_knots": "fast"}},
    )
    assert response.status_code == 422


def test_map_endpoint_returns_html(client: TestClient) -> None:
    response = client.get("/map")
    assert response.status_code == 200
    assert "text/html" in response.headers["content-type"]
    assert "plotly" in response.text.lower()


def test_docs_endpoint(client: TestClient) -> None:
    response = client.get("/docs")
    assert response.status_code == 200
