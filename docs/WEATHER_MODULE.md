# JUMARA.ai – időjárásmodul műszaki terv

## Cél
A gazdálkodó egy helyen lássa a GPS-helyzetéhez vagy kiválasztott parcellájához tartozó aktuális időjárást, előrejelzést és a csapadékzónák várható vonulását.

## Képernyők és funkciók
1. Kezdőlapi kompakt időjárásjelző: ikon + hőmérséklet; adat hiányában semleges felhő ikon, nem hamis derült jelzés.
2. Meteorológiai állomás: aktuális hőmérséklet, hőérzet, páratartalom, légnyomás, szél és széllökés.
3. Óránkénti előrejelzés: következő 24 óra.
4. Napi előrejelzés: legfeljebb 16 nap, a hosszabb távú bizonytalanság jelzésével.
5. Agrárnézet: ET0, talajhőmérséklet és talajnedvesség modellbecslése.
6. Radar: kétórás animált megfigyelési sorozat, legfeljebb 60 perces nowcast, mozgásnyilak és zivatarcella-jelölések.
7. Helyválasztás: GPS és mentett koordináták. A jelenlegi kézi koordináta-lista később a Parcellák modul közös adatmodelljére cserélendő.

## Adatforrások és frissítési rend
- Alap időjárás/forecast: Open-Meteo API. A modelladat nem helyszíni szenzormérés.
- Radar/nowcast: LibreWXR nyilvános API, európai OPERA radarforrás. Metadata: `/public/weather-maps.json`; radar tiles: RainViewer-kompatibilis v2 tile URL; storm cells: `/v2/storm-cells`.
- Radar: metadata frissítés 5 percenként; 10 perces radar-képkocka ütemezés a szolgáltató szerint.
- Meteorológiai állomás: frissítés kézi kérésre és 10 percenként, amíg a képernyő nyitva van.
- A radarképkockák és a nowcast külön megfigyelés/előrejelzésként vannak kezelve. A nowcast extrapoláció, nem garancia; újonnan kialakuló csapadékot nem feltétlenül jelez előre.
- A radar képernyőn az OpenStreetMap és LibreWXR forrásmegjelölés jelenik meg.

## Jelenlegi implementáció állapota
- Meglévő Open-Meteo aktuális, órás, 16 napos és agráradat lekérés megmarad.
- GPS-engedélykérés és mentett koordináták megmaradnak.
- A korábbi RainViewer lekérés helyett LibreWXR metadata, megfigyelési/nowcast képkocka-lejátszás, nyíl/cella tile overlay és storm-cell GeoJSON jelölés kerül be.
- A radar metadata és a zivatarcella réteg 5 percenként frissül.
- Az időjárás állomás adatai 10 percenként frissülnek, amíg a képernyő aktív.
- A kezdőlapi üres állapot nem mutat téves napsütést.

## Ismert korlátok / következő fejlesztési kapuk
- A nyilvános LibreWXR szerver működése és kapacitása külső szolgáltatótól függ; SLA nincs. Kereskedelmi, nagyobb felhasználószámú használat előtt saját üzemeltetés vagy szolgáltatói megállapodás szükséges.
- A nyilvános radar szerver egészségi állapota ellenőrizhető, de a szerbiai/vojvodinai pixel-lefedettséget valós készüléken és helyi időjárási esemény alatt is ellenőrizni kell.
- A nowcast minősége csapadéktípustól és radarlefedettségtől függ; 30–60 perc között gyorsan romolhat.
- A parcellák adatmodellje még nincs kész; jelenleg külön mentett koordinátákkal lehet tesztelni.
- A GPS és időjárási API valós telefonos tesztje szükséges. A CI build önmagában nem igazolja a GPS, WebView, térképcsempék vagy a felhasználói élmény helyes működését.
- Az Open-Meteo és LibreWXR licencét, forrásmegjelölési és kereskedelmi feltételeit a JUMARA nyilvános/üzleti kiadása előtt újra ellenőrizni kell.

## Elfogadási tesztek
1. A meteorológiai állomás GPS-engedély után betölti a koordinátához tartozó adatokat.
2. Mentett koordinátára váltva minden időjárási adat és a radar középpontja is az új helyre áll.
3. A radar legalább egy megfigyelési képkockát és – ha a szolgáltató ad – jövőbeli képkockákat is megjelenít.
4. A lejátszás, szünet, idővonal és „Most” vezérlés működik.
5. A csapadékmozgás nyilak és zivatarcella-jelölések megjelennek, ha a forrás adatot szolgáltat.
6. A radar metadata és a meteorológiai adatok frissülnek a megadott ciklusban.
7. Adatforrás-hiba esetén a képernyő érthető hibajelzést ad, nem jelenít meg kitalált adatot.
8. A kezdőlap, JUMIS logó és az elfogadott elrendezés változatlan marad.
