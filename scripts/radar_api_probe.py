#!/usr/bin/env python3
"""Non-blocking live probe for current OPERA composite query variants."""
import datetime as dt
import json
import urllib.error
import urllib.parse
import urllib.request

now = dt.datetime.now(dt.timezone.utc) - dt.timedelta(minutes=10)
start = now - dt.timedelta(hours=3)
fmt = lambda value: value.strftime("%Y-%m-%dT%H:%MZ")
period = f"{fmt(start)}/{fmt(now)}"
coords = "POLYGON((16.1 44.3,24.1 44.3,24.1 48.0,16.1 48.0,16.1 44.3))"
base = "https://api.meteogate.eu/eu-eumetnet-weather-radar"
tests = [
    ("area RATE:comp", "/collections/observations/area", {
        "coords": coords, "datetime": period, "parameter-name": "RATE:comp", "f": "CoverageJSON", "crs": "OGC:CRS84"
    }),
    ("area DBZH:comp", "/collections/observations/area", {
        "coords": coords, "datetime": period, "parameter-name": "DBZH:comp", "f": "CoverageJSON", "crs": "OGC:CRS84"
    }),
    ("area RATE", "/collections/observations/area", {
        "coords": coords, "datetime": period, "parameter-name": "RATE", "f": "CoverageJSON", "crs": "OGC:CRS84"
    }),
    ("OPERA location RATE GeoTIFF", "/collections/observations/locations/0-20010-0-OPERA", {
        "datetime": period, "standard_name": "RATE", "method": "comp", "format": "GeoTIFF", "f": "CoverageJSON"
    }),
    ("OPERA location DBZH GeoTIFF", "/collections/observations/locations/0-20010-0-OPERA", {
        "datetime": period, "standard_name": "DBZH", "method": "comp", "format": "GeoTIFF", "f": "CoverageJSON"
    }),
]
for label, path, params in tests:
    url = base + path + "?" + urllib.parse.urlencode(params)
    req = urllib.request.Request(url, headers={
        "Accept": "application/json, application/prs.coverage+json",
        "User-Agent": "JUMARA.ai radar API probe",
    })
    try:
        with urllib.request.urlopen(req, timeout=20) as response:
            body = response.read()
            status = response.status
            content_type = response.headers.get("Content-Type")
    except urllib.error.HTTPError as error:
        body, status, content_type = error.read(), error.code, error.headers.get("Content-Type")
    print("TEST:", label, "HTTP:", status, "TYPE:", content_type, "BYTES:", len(body))
    if status == 200 and body:
        try:
            payload = json.loads(body)
            coverages = payload.get("coverages") or [payload]
            print("ROOT:", payload.get("type"), "ROOT_KEYS:", sorted(payload.keys()), "COVERAGES:", len(coverages))
            for index, coverage in enumerate(coverages[:2]):
                axes = coverage.get("domain", {}).get("axes", {})
                ranges = coverage.get("ranges", {})
                print("  COVERAGE", index, "AXES:", {
                    key: len(value.get("values", [])) for key, value in axes.items()
                })
                print("  RANGES:", {
                    key: {"axisNames": value.get("axisNames"), "shape": value.get("shape"),
                          "values_count": len(value.get("values", [])) if isinstance(value.get("values"), list) else None}
                    for key, value in ranges.items()
                })
        except Exception as error:
            print("  NON_JSON_OR_UNEXPECTED:", repr(error), body[:300])
