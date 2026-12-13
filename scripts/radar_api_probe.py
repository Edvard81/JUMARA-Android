#!/usr/bin/env python3
"""Probe the documented OPERA composite endpoint and report CoverageJSON grid shape."""
import datetime as dt
import json
import urllib.error
import urllib.parse
import urllib.request

now = dt.datetime.now(dt.timezone.utc) - dt.timedelta(minutes=10)
start = now - dt.timedelta(hours=2)
fmt = lambda value: value.strftime("%Y-%m-%dT%H:%MZ")
period = f"{fmt(start)}/{fmt(now)}"
base = "https://api.meteogate.eu/eu-eumetnet-weather-radar/collections/observations/locations/0-20010-0-OPERA"
tests = [
    ("RATE ODIM CoverageJSON", {"datetime": period, "standard_name": "RATE", "method": "comp", "format": "ODIM", "f": "CoverageJSON"}),
    ("DBZH ODIM CoverageJSON", {"datetime": period, "standard_name": "DBZH", "method": "comp", "format": "ODIM", "f": "CoverageJSON"}),
    ("RATE COG CoverageJSON", {"datetime": period, "standard_name": "RATE", "method": "comp", "format": "COG", "f": "CoverageJSON"}),
    ("ACRR ODIM CoverageJSON", {"datetime": period, "standard_name": "ACRR", "method": "comp", "format": "ODIM", "f": "CoverageJSON"}),
]
for label, params in tests:
    url = base + "?" + urllib.parse.urlencode(params)
    req = urllib.request.Request(url, headers={"Accept": "application/json, application/prs.coverage+json", "User-Agent": "JUMARA.ai radar API probe"})
    try:
        with urllib.request.urlopen(req, timeout=25) as response:
            body, status, content_type = response.read(), response.status, response.headers.get("Content-Type")
    except urllib.error.HTTPError as error:
        body, status, content_type = error.read(), error.code, error.headers.get("Content-Type")
    except Exception as error:
        print("TEST:", label, "ERROR:", repr(error))
        continue
    print("TEST:", label, "HTTP:", status, "TYPE:", content_type, "BYTES:", len(body))
    if not body:
        continue
    try:
        payload = json.loads(body)
        print("ROOT:", payload.get("type"), "KEYS:", sorted(payload.keys()))
        print("LINKS:", json.dumps(payload.get("links", []), ensure_ascii=False)[:2500])
        coverages = payload.get("coverages") or [payload]
        print("COVERAGES:", len(coverages))
        for ci, coverage in enumerate(coverages[:2]):
            axes = coverage.get("domain", {}).get("axes", {})
            ranges = coverage.get("ranges", {})
            print("COVERAGE", ci, "AXES:", {k: {"n": len(v.get("values", [])), "first": v.get("values", [])[:2]} for k,v in axes.items()})
            print("RANGES:", {k: {"axisNames":v.get("axisNames"),"shape":v.get("shape"),"values_count":len(v.get("values",[])) if isinstance(v.get("values"),list) else None} for k,v in ranges.items()})
            print("PARAMETERS:", json.dumps(coverage.get("parameters", {}), ensure_ascii=False)[:1200])
    except Exception as error:
        print("NON_JSON:", repr(error), "BODY:", body[:400])
