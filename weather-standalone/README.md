# JUMARA Weather Lab

Independent Android application project for developing and validating the JUMARA weather experience before integration into the main app.

- Package: `ai.jumara.weatherlab`
- Initial target region: Vojvodina, Serbia
- Radar source under evaluation: OPERA / MeteoGate RATE (mm/h)
- Base map: OpenStreetMap tiles
- Satellite cloud layer: separate opt-in overlay, disabled by default
- Build: `gradle -p weather-standalone assembleDebug`

The project is intentionally isolated from the production JUMARA app. It will be integrated only after device testing confirms that the radar frames change over time and the map controls behave correctly.
