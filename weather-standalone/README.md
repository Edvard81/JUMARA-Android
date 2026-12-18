# JUMARA Weather Lab

Independent Android application project for developing and validating the JUMARA weather experience before integration into the main app.

- Package: `ai.jumara.weatherlab`
- Initial target region: Vojvodina, Serbia
- Radar source under evaluation: OPERA / MeteoGate RATE (mm/h)
- Base map: OpenStreetMap tiles
- Satellite cloud layer: deferred in the standalone test app until the rainfall radar is stable
- Build: `gradle -p weather-standalone assembleDebug`

The latest OPERA RATE frame is displayed as soon as it is decoded; up to eight earlier observations populate the animation timeline. The cloud/satellite overlay is intentionally deferred here so it cannot block or cover the rainfall radar. The project is isolated from the production JUMARA app and will be integrated only after device testing confirms that the radar frames change over time and the map controls behave correctly. The Weather Lab build also probes the live OPERA endpoint and validates that its ODIM file contains a two-dimensional RATE raster before producing an APK.
