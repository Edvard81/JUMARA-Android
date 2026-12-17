#!/usr/bin/env python3
"""Probe the exact EUMETSAT WMS satellite layers used by JUMARA."""
import struct
import urllib.parse
import urllib.request

BASE = "https://view.eumetsat.int/geoserver/ows"
BBOX = "18,44,22,47"

for layer in ("msg_fes:rgb_natural", "msg_fes:ir108"):
    params = {
        "service": "WMS",
        "request": "GetMap",
        "version": "1.1.1",
        "layers": layer,
        "styles": "",
        "srs": "EPSG:4326",
        "bbox": BBOX,
        "width": "512",
        "height": "512",
        "format": "image/png",
        "transparent": "true",
    }
    url = BASE + "?" + urllib.parse.urlencode(params)
    request = urllib.request.Request(
        url,
        headers={"User-Agent": "JUMARA.ai WMS diagnostics", "Accept": "image/png"},
    )
    with urllib.request.urlopen(request, timeout=30) as response:
        content_type = response.headers.get("Content-Type", "")
        payload = response.read()
    if not payload.startswith(b"\\x89PNG\\r\\n\\x1a\\n"):
        raise RuntimeError(
            f"{layer}: expected PNG image, got content-type={content_type!r}, "
            f"body={payload[:200]!r}"
        )
    width, height = struct.unpack(">II", payload[16:24])
    if width < 32 or height < 32:
        raise RuntimeError(f"{layer}: unexpectedly small WMS image {width}x{height}")
    print(f"WMS_OK layer={layer} content_type={content_type} size={width}x{height} bytes={len(payload)}")
