# JUMARA.ai — Android

A JUMARA.ai natív Android-alkalmazásának nyílt fejlesztési tárhelye.

## Első mérföldkő

- Kotlin + Jetpack Compose alapú natív Android-alkalmazás
- Magyar nyelvű, mobilra optimalizált kezdőképernyő
- Moduláris gazdasági áttekintő
- GPS-alapú meteorológiai állomás, csapadékradar, óránkénti és 16 napos előrejelzés
- Menthető parcella-koordináták és helyszínenkénti időjárás
- GitHub Actions automatikus APK-build és kiadás

## APK-frissítés és aláírás

A kiadott APK-k azonos, tartós Android-aláírókulccsal készülnek. Ez szükséges ahhoz, hogy az új verzió a telepített alkalmazás fölé települjön, az alkalmazás adatai megtartásával.

A GitHub repository **Settings → Secrets and variables → Actions** részében az alábbi repository secret szükséges:

- `JUMARA_SIGNING_PASSWORD`: a projektben tárolt, titkosított aláírókulcs feloldó jelszava.

A titkosított kulcs fájlja: `signing/jumara-release.jks.enc.b64`. A nyers aláírókulcs nem kerül a repositoryba.

**Egyszeri átállás:** a korábbi 0.1.4 fejlesztői APK ideiglenes kulccsal készült, ezért az első, tartós kulccsal aláírt kiadás előtt egyszeri eltávolítás/újratelepítés szükséges lehet. Ettől kezdve az azonos aláírókulccsal kiadott frissítések normál Android-frissítésként telepíthetők.

## Technológia

- Kotlin
- Jetpack Compose
- Open-Meteo előrejelzési API
- RainViewer radar és OpenStreetMap háttértérkép
- Google Play Services helymeghatározás

## Weather data licensing

The current Open-Meteo and RainViewer endpoints are prototype integrations. Their public free endpoints have non-commercial / personal-use restrictions. Before JUMARA is distributed as a commercial or subscription-supported product, obtain the providers' commercial permission or replace these endpoints with sources whose licences explicitly permit that use. Open-Meteo data attribution is shown in the app; the RainViewer map attribution links to its provider. RainViewer's current public endpoint supplies past radar tiles, not future radar nowcast.


## Radar release verification

Version 0.2.4 adds continuous pinch scaling between tile zoom levels and reports the number of non-transparent rainfall pixels decoded from OPERA RATE frames. A successful APK build is not treated as proof of correct on-device rendering; visual verification remains required.
