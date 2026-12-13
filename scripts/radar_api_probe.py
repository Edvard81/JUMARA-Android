#!/usr/bin/env python3
"""Probe documented OPERA composite response formats; never fail the build on provider outages."""
import datetime as dt
import json
import urllib.error
import urllib.parse
import urllib.request

now = dt.datetime.now(dt.timezone.utc) - dt.timedelta(minutes=10)
start = now - dt.timedelta(hours=2)
fmt = lambda value: value.strftime("%Y-%m-%dT%H:%MZ")
period = f"{fmt(start)}/{fmt(now)}"
base = "https://api.meteogate.eu/eu-eumetnet-weather-radar"
endpoint = "/collections/observations/locations/0-20010-0-OPERA"
tests = [
    ("RATE COG CoverageJSON", {"datetime": period, "standard_name": "RATE", "method": "comp", "format": "COG", "f": "CoverageJSON"}),
    ("RATE ODIM CoverageJSON", {"datetime": period, "standard_name": "RATE", "method": "comp", "format": "ODIM", "f": "CoverageJSON"}),
    ("DBZH COG CoverageJSON", {"datetime": period, "standard_name": "DBZH", "method": "comp", "format": "COG", "f": "CoverageJSON"}),
    ("RATE COG direct", {"datetime": period, "standard_name": "RATE", "method": "comp", "format": "COG"}),
]
for label, params in tests:
    url = base + endpoint + "?" + urllib.parse.urlencode(params)
    req = urllib.request.Request(url, headers={"Accept": "application/json, application/prs.coverage+json, image/tiff, */*", "User-Agent": "JUMARA.ai radar API probe"})
    try:
        with urllib.request.urlopen(req, timeout=25) as response:
            body, status, content_type = response.read(), response.status, response.headers.get("Content-Type")
            final_url = response.geturl()
    except urllib.error.HTTPError as error:
        body, status, content_type, final_url = error.read(), error.code, error.headers.get("Content-Type"), url
    except Exception as error:
        print("TEST:", label, "ERROR:", repr(error))
        continue
    print("TEST:", label, "HTTP:", status, "TYPE:", content_type, "BYTES:", len(body), "URL:", final_url)
    if not body:
        continue
    try:
        payload = json.loads(body)
        print("ROOT:", payload.get("type"), "KEYS:", sorted(payload.keys()))
        print("LINKS:", json.dumps(payload.get("links", []), ensure_ascii=False)[:5000])
        axes = payload.get("domain", {}).get("axes", {})
        ranges = payload.get("ranges", {})
        print("AXES:", {key: {"n": len(value.get("values", [])), "first": value.get("values", [])[:3]} for key, value in axes.items()})
        print("RANGES:", {key: {"axisNames": value.get("axisNames"), "shape": value.get("shape"), "values_count": len(value.get("values", [])) if isinstance(value.get("values"), list) else None} for key, value in ranges.items()})
        print("META:", json.dumps(payload.get("metocean:radar_meta", {}), ensure_ascii=False)[:2000])
    except Exception:
        print("BODY_PREFIX:", body[:500])
