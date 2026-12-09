#!/usr/bin/env bash
set -euo pipefail

# Run the historical CSV generator if missing.
if [[ ! -f "data/historical_readings.csv" ]]; then
    echo "Generating historical CSV (one-time, ~131,400 rows)..."
    uv run python data_generator.py
fi

uv run uvicorn poseidon.main:app --reload --host 0.0.0.0 --port 8000
