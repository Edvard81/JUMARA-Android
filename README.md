# JUMARA.ai — Android

A JUMARA.ai natív Android-alkalmazásának nyílt fejlesztési tárhelye.

## Első mérföldkő

- Kotlin + Jetpack Compose alapú natív Android-alkalmazás
- Magyar nyelvű, mobilra optimalizált kezdőképernyő
- Moduláris gazdasági áttekintő
- GitHub Actions automatikus APK-build

## APK készítése

A GitHub Actions minden `main` ágra történő push után elkészíti a debug APK-t. Az APK a sikeres futás **Artifacts** részéből tölthető le.

Ez jelenleg fejlesztői tesztverzió. A gazdasági modulok, felhőszinkronizálás, offline adatbázis és az éles, aláírt kiadás fokozatosan készülnek el.

## Technológia

- Kotlin
- Jetpack Compose
- Android Gradle Plugin
