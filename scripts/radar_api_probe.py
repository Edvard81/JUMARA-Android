#!/usr/bin/env python3
"""Live, non-blocking smoke probe for the public OPERA/MeteoGate area endpoint."""
import datetime as dt
import json
import urllib.parse
import urllib.request

now = dt.datetime.now(dt.timezone.utc) - dt.timedelta(minutes=5)
start = now - dt.timedelta(hours=2)
fmt = lambda value: value.strftime("%Y-%m-%dT%H:%MZ")
coords = "POLYGON((16.1 44.3,24.1 44.3,24.1 48.0,16.1 48.0,16.1 44.3))"
query = urllib.parse.urlencode({
    "coords": coords,
    "datetime": f"{fmt(start)}/{fmt(now)}",
    "parameter-name": "RATE:comp",
    "f": "CoverageJSON",
})
url = "https://api.meteogate.eu/eu-eumetnet-weather-radar/collections/observations/area?" + query
request = urllib.request.Request(url, headers={
    "Accept": "application/prs.coverage+json, application/json",
    "User-Agent": "JUMARA.ai radar API probe",
})
try:
    with urllib.request.urlopen(request, timeout=25) as response:
        body = response.read()
        print("HTTP_STATUS:", response.status)
        print("CONTENT_TYPE:", response.headers.get("Content-Type"))
    payload = json.loads(body)
    coverages = payload.get("coverages") or [payload]
    print("ROOT_TYPE:", payload.get("type"))
    print("ROOT_KEYS:", sorted(payload.keys()))
    print("COVERAGE_COUNT:", len(coverages))
    for index, coverage in enumerate(coverages[:3]):
        axes = coverage.get("domain", {}).get("axes", {})
        ranges = coverage.get("ranges", {})
        print("COVERAGE", index, "AXES:", {
            key: {"keys": sorted(value.keys()), "count": len(value.get("values", []))}
            for key, value in axes.items()
        })
        print("COVERAGE", index, "RANGES:", {
            key: {
                "axisNames": value.get("axisNames"),
                "shape": value.get("shape"),
                "values_type": type(value.get("values")).__name__,
                "values_count": len(value.get("values", [])) if isinstance(value.get("values"), list) else None,
            }
            for key, value in ranges.items()
        })
except Exception as error:
    print("RADAR_API_PROBE_FAILED:", repr(error))
    raise
