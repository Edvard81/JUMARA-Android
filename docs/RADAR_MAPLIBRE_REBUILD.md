# Radar rebuild decision – MapLibre Native

## Why the current map implementation is being replaced

The current radar screen uses a hand-built OSM tile canvas, custom Mercator camera math, and a Compose transform-gesture handler. The 0.2.1/0.2.2 device reports show that the map's zoom and animation experience is not acceptable. Continuing to patch the custom map renderer is not the preferred route.

## Chosen map engine

Use MapLibre Native Android with the OpenGL ES renderer:
- Maven artifact: `org.maplibre.gl:android-sdk-opengl:13.6.1`
- MapLibre handles map tile rendering, pan/pinch gestures, camera zoom, and georeferenced image overlays.
- OpenFreeMap Liberty style is the initial no-key base style.
- Keep the existing EUMETNET OPERA data source and the JHDF/Proj4J decoder for the first native prototype.
- Display the OPERA raster using a MapLibre `ImageSource` + `RasterLayer`, with the four geographic corners transformed from the OPERA projection rather than stretching to an axis-aligned bounding box.

## Data products

The EUMETNET ORD documentation currently lists OPERA composite products for instantaneous rain rate (RATE) and one-hour accumulation (ACRR), available as ODIM HDF5 and Cloud Optimized GeoTIFF, CC BY 4.0. The next data validation step is to test both RATE and ACRR against current returned metadata and verify the decoded units/metadata before deciding which selector to expose.

## Acceptance gates before release

1. MapLibre dependency resolves and debug/release APK builds.
2. Base map renders on the target Android device.
3. One-finger pan and two-finger pinch work without custom gesture code.
4. Plus/minus controls change the native map camera.
5. A real OPERA frame appears at the correct Vojvodina location and remains georeferenced while zooming/panning.
6. Frame changes update the overlay; play/pause/slider/Now all select real downloaded frames.
7. Radar screen uses the available height without large empty margins.
8. No new release is published until CI passes; final touch/visual confirmation still requires the user's Redmi device.

## Important limitation

A successful CI build does not prove that OpenFreeMap tiles, MeteoGate data, GPU rendering, or touch gestures work on the user's phone. Those remain explicit device acceptance tests.
