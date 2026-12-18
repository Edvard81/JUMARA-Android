#!/usr/bin/env python3
"""Inspect a live OPERA RATE rainfall composite and its actual ODIM HDF5 raster."""
import datetime as dt
import io
import json
import urllib.parse
import urllib.request
from pathlib import Path
import numpy as np
import h5py

now = dt.datetime.now(dt.timezone.utc) - dt.timedelta(minutes=5)
start = now - dt.timedelta(hours=2)
fmt = lambda value: value.strftime("%Y-%m-%dT%H:%MZ")
period = f"{fmt(start)}/{fmt(now)}"
base = "https://api.meteogate.eu/eu-eumetnet-weather-radar/collections/observations/locations/0-20010-0-OPERA"
params = {"datetime": period, "standard_name": "RATE", "method": "comp", "format": "ODIM", "f": "CoverageJSON"}
url = base + "?" + urllib.parse.urlencode(params)
req = urllib.request.Request(url, headers={"Accept": "application/prs.coverage+json", "User-Agent": "JUMARA.ai radar API probe"})
with urllib.request.urlopen(req, timeout=30) as response:
    payload = json.loads(response.read())
print("METEOGATE_TYPE:", payload.get("type"))
links = [item.get("href") for item in payload.get("links", []) if item.get("rel") == "items" and item.get("type") == "application/x-odim"]
print("ODIM_FILES:", len(links))
if not links:
    raise RuntimeError("No ODIM HDF5 data links returned")
sample_url = links[-1]
print("SAMPLE_URL:", sample_url)
with urllib.request.urlopen(urllib.request.Request(sample_url, headers={"User-Agent": "JUMARA.ai radar data"}), timeout=45) as response:
    binary = response.read()
print("HDF5_BYTES:", len(binary))
Path("radar-probe").mkdir(exist_ok=True)
Path("radar-probe/opera-sample.h5").write_bytes(binary)
with h5py.File(io.BytesIO(binary), "r") as h5:
    quantity = h5["/dataset1/data1/what"].attrs.get("quantity")
    if isinstance(quantity, np.ndarray):
        quantity = quantity.item()
    if isinstance(quantity, bytes):
        quantity = quantity.decode("ascii", errors="replace")
    quantity = str(quantity).strip().upper()
    if quantity != "RATE":
        raise RuntimeError(f"Expected rainfall intensity RATE data, received {quantity!r}")
    raster = h5["/dataset1/data1/data"][...]
    if raster.ndim != 2:
        raise RuntimeError(f"Expected a 2D radar raster, received shape {raster.shape}")
    print("VALIDATED_QUANTITY:", quantity, "RASTER_SHAPE:", raster.shape)

    def visitor(name, obj):
        if isinstance(obj, h5py.Dataset):
            print("DATASET:", "/" + name, "SHAPE:", obj.shape, "DTYPE:", obj.dtype, "SAMPLE:", repr(obj[...].reshape(-1)[:12].tolist()))
        elif isinstance(obj, h5py.Group):
            print("GROUP:", "/" + name)
        for key, value in obj.attrs.items():
            if key in ("gain", "offset", "nodata", "undetect", "projdef", "xsize", "ysize", "xscale", "yscale", "xoff", "yoff", "LL_lon", "LL_lat", "UL_lon", "UL_lat", "UR_lon", "UR_lat", "LR_lon", "LR_lat", "product", "object", "date", "time", "startdate", "starttime", "enddate", "endtime", "quantity", "unit"):
                print("ATTR:", "/" + name, key, repr(value))
    h5.visititems(visitor)
    raster = h5["/dataset1/data1/data"][...]
    valid = raster[np.isfinite(raster) & (raster > -1000.0)]
    rain = valid[(valid >= 0.1) & (valid < 300.0)]
    print("VALID_PIXELS:", int(valid.size), "POSITIVE_RATE_PIXELS:", int(rain.size),
          "MIN:", float(valid.min()) if valid.size else None,
          "P50/P90/P95/P99:", np.percentile(valid, [50, 90, 95, 99]).tolist() if valid.size else None,
          "MAX:", float(valid.max()) if valid.size else None)
    if rain.size:
        print("RAIN_RATE_HISTOGRAM_MM_H:", np.histogram(rain, bins=[0.1, 0.5, 1, 2, 5, 10, 20, 50, 100, 300])[0].tolist())
    print("ROOT_ATTRS:", {k: repr(v) for k,v in h5.attrs.items()})
