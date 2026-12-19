# Deň — Android weather & calendar widget

Samostatná Android aplikácia v slovenčine: hodiny, počasie podľa GPS, predpoveď na päť dní, meniny, budík a kalendáre. Aktuálna verzia **0.17.0**, Android **11 a novší**. Balík aplikácie: `sk.marek.den`.

## Funkcie

- Tmavý priesvitný widget bez rámčekov: veľké hodiny, dátum s meninami, aktuálne počasie s dnešným maximom/minimom a mestom, predpoveď na päť nasledujúcich dní s ikonami.
- Ťuknutie na hodiny alebo budík otvorí systémové Hodiny. Ťuknutie na počasie alebo pás predpovede otvorí detail miesta na Windy.com.
- Slovenské meniny uložené offline. Najbližší budík je v samostatnej pilulke.
- Google/Gmail a Outlook udalosti v jednom zozname podľa času, horizont 14 dní. Farebná bodka a popis ukazujú kalendár (Outlook oranžová, Google modrá). Celodenné udalosti idú za časovanými. Nadpis typu **Dnes · 3 udalosti** počíta všetky udalosti zobrazeného dňa vrátane skončených; zobrazujú sa najbližšie, ktoré ešte len budú. Ak dnes už nič nie je, zobrazí sa najbližší ďalší deň.
- Ťuknutie na udalosť otvorí jej detail. Nadpis s počtom otvorí celý deň a **+** natívny formulár novej udalosti (Google Kalendár, ktorý vidí aj kalendáre Outlooku synchronizované do Androidu; bez Google kalendára Outlook).
- Bez tlačidiel obnovy: widget sa obnovuje sám.
- Pripomenutia udalostí s predstihom 0/5/15/30/60 minút; celodenné udalosti o 9:00.
- Voliteľný tichý prehľad dňa v oznámeniach. Nezvoní, nevibruje a nebudí displej. Na zamknutej obrazovke sa ukáže, len ak systém neskrýva tiché oznámenia; Xiaomi HyperOS ich predvolene skrýva. Na čistom Androide je v stavovom riadku aktuálna teplota, HyperOS tam kreslí ikonu aplikácie.

Google/Gmail označuje Google kalendár synchronizovaný do Androidu. Aplikácia nečíta e-maily. Outlook musí exportovať kalendáre do systému; firemná politika to môže obmedziť.

## Zostavenie

Otvor koreň repozitára v Android Studio, prípadne použi JDK 17 alebo novší, Android SDK Platform 36 a Gradle wrapper v repozitári. Nastav `ANDROID_HOME` na SDK alebo vytvor lokálny `local.properties` so `sdk.dir=...`.

Windows:

```powershell
.\scripts\build.ps1
```

Skript zostaví debug APK, spustí unit testy a Android lint. APK a jeho SHA256 uloží do ignorovaného priečinka `artifacts/`.

Priame príkazy na Windows:

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

Linux/macOS:

```sh
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

Výstup: `app/build/outputs/apk/debug/app-debug.apk`. Projekt obsahuje jediný modul `:app`; nemá závislosť na finančnej aplikácii Tok ani na pôvodnom spoločnom pracovnom priečinku.

## Inštalácia a aktualizácia

```sh
adb -s SERIAL install -r app/build/outputs/apk/debug/app-debug.apk
```

Na Windows možno použiť pomocný skript pre Xiaomi USB inštaláciu:

```powershell
.\scripts\install-phone.ps1 -Serial SERIAL -Apk app/build/outputs/apk/debug/app-debug.apk -ExpectedLabel 'Deň'
```

Skript potvrdzuje iba USB inštalačný dialóg zodpovedajúci názvu aplikácie. Pred spustením povoľ USB ladenie a inštaláciu na svojom zariadení.

Pri oddelení projektu zostali `applicationId`, namespace, triedy komponentov a verzia nezmenené. Aktualizácia nainštalovanej aplikácie vyžaduje rovnaký podpisový kľúč. Debug zostavenie na inom počítači obvykle používa iný kľúč; podpisové kľúče nie sú súčasťou repozitára. Pre zachovanie údajov nepoužívaj odinštalovanie ako náhradu aktualizácie.

## Nastavenie v mobile

1. Povoľ čítanie kalendárov a vyber synchronizované kalendáre.
2. V Outlooku zapni **Nastavenia účtu → Kalendár → Synchronizovať kalendáre**. Pri Google účte zapni synchronizáciu kalendára.
3. Pre počasie povoľ polohu. Pre zmenu mesta na pozadí nastav v systéme **Povoliť vždy**.
4. Pridaj widget cez aplikáciu alebo systémový výber widgetov. Na Xiaomi môže byť potrebný výber **Widgety systému Android → Deň**.
5. Ak chceš pripomenutia, zapni ich v Deň a povoľ oznámenia aj systémový prístup **Budíky a pripomenutia**.
6. Tichý prehľad na lockscreen zapni samostatne. Jeho názvy udalostí môžu byť viditeľné bez odomknutia.

Widget má cieľový rozmer 4 × 4 bunky a povoľuje zmenšenie od 250 × 150 dp. Podľa dostupnej výšky používa plné rozloženie s dvomi udalosťami (od 320 dp), stredné s predpoveďou a jednou udalosťou (od 236 dp) alebo malé 4 × 2 s hodinami, počasím, udalosťou a budíkom. Panel sa natiahne na celú výšku bunky, takže existujúci 4 × 4 widget zaberá rovnaké miesto ako predtým. Počet buniek a skutočnú výšku určuje launcher. Existujúci widget môže po aktualizácii ponechať pôvodne rezervovaný priestor: podrž ho, vyber Prispôsobiť veľkosť a potiahni spodnú hranu nahor. Na Xiaomi 13 Lite bolo overené uvoľnenie jedného riadka pri zachovaní plného rozloženia.

Kalendáre sa načítajú pri pravidelnej obnove a, kým proces aplikácie beží, aj pri zmene v systémovom kalendári a pri zapnutí displeja. Načítavajú sa kalendáre už synchronizované v mobile; aplikácia nevynucuje cloudovú synchronizáciu Google alebo Outlook účtu. Nastavenia otvoríš ikonou aplikácie Deň alebo ťuknutím na okraj widgetu.

## Súkromie a oprávnenia

- Kalendáre sa čítajú z Android Calendar Provider. Tlačidlo + odovzdá vytvorenie udalosti natívnej aplikácii; samo nič nezapisuje.
- Poloha sa pred požiadavkou zaokrúhli na dve desatinné miesta a posiela Open-Meteo a systémovému geokóderu pre názov mesta. Neukladá sa história polohy.
- Po otvorení podrobnej predpovede sa zaokrúhlená poloha z posledného počasia odovzdá v odkaze Windy.com. Pri chýbajúcej polohe, vypnutom počasí alebo odobratom prístupe k polohe sa otvorí iba hlavná stránka Windy. Samotný widget naďalej načítava počasie z Open-Meteo.
- Udalosti sa neposielajú na náš server; synchronizáciu vytvorených udalostí vykonáva existujúci Google/Outlook adaptér v mobile.
- Cache obsahuje posledné počasie a polohu; pri vypnutí počasia sa odstráni. Systémové zálohovanie aplikácie je vypnuté.
- Pripomenutia majú samostatný kanál; prehľad dňa je predvolene bez zvuku a vibrácií. Rešpektujú systémové nastavenia a režim Nerušiť.

Repozitár obsahuje zdroje, testovacie ukážky a verejný dataset menín. Prevádzkové logy, screenshoty z telefónu, exporty účtov a podpisové kľúče sem nepatria.

## Obnova a obmedzenia

Počasie sa obnovuje približne každých 30 minút cez vlastnú trvalú úlohu JobScheduler so sieťovou podmienkou. Plánovanie nezávisí od periodických broadcastov launchera a obnoví sa po reštarte aj aktualizácii aplikácie. Widget a zapnutý prehľad na zamknutej obrazovke používajú spoločnú úlohu; opakované prekreslenie neposúva jej termín. Android môže beh odložiť pri úspore energie alebo bez siete. Pri rozsvietení displeja sa zastarané údaje obnovia aj v bežiacom procese.

Ak nová poloha nie je dostupná, počasie sa načíta pre posledné známe miesto. Povolenie polohy „vždy“ je potrebné na automatickú zmenu mesta na pozadí; samotná obnova počasia pre už uložené miesto nevyžaduje nový GPS fix. Pri vypnutí počasia alebo odobratí povolenia polohy sa uložené súradnice nepoužijú na požiadavku. Počasie je modelový odhad Open-Meteo s časom modelových údajov. Chýbajúce dni predpovede zobrazia pomlčky.

Kalendáre zahŕňajú opakovania cez systémové `Instances`, vynechajú zrušené a odmietnuté udalosti. Možnosti natívneho formulára, dostupné účty a vzhľad denného zobrazenia riadi Google Kalendár alebo Outlook. Ak cieľová aplikácia chýba, zobrazí sa správa; Outlook sa nenahrádza Google Kalendárom. Detail udalosti používa Android provider ID cez Google Kalendár, ktorý dokáže zobraziť aj exportované Outlook udalosti.

Na Xiaomi sa najbližšie budenie číta aj z `next_alarm_clock_formatted`: štandardné Android rozhranie môže na tomto zariadení zameniť polnočnú údržbu kalendára za budík. Po ukončení procesu sa údaj obnoví pri ďalšej obnove widgetu.

Prehľad dňa je oznámenie s nízkou dôležitosťou v kanáli **Prehľad dňa**. Zbalený ukazuje teplotu, stav, mesto, najbližšiu udalosť a budík; rozbalený aj predpoveď na štyri dni, tri udalosti a meniny. Odosiela sa znova iba vtedy, keď sa jeho obsah zmení, takže Xiaomi nastavenie „rozsvietiť displej pri oznámení“ ho nespúšťa. Starý kanál s predvolenou dôležitosťou aplikácia pri aktualizácii zmaže. Ťuknutie otvorí Deň; oznámenie nemá tlačidlá.

Xiaomi HyperOS skrýva tiché oznámenia na zamknutej obrazovke (`hideSilentNotificationsOnLockscreen`), takže prehľad tam bez zmeny tohto systémového nastavenia nie je. Zapnúť ho možno cez `adb shell settings put secure lock_screen_show_silent_notifications 1`; potom sa na zamknutej obrazovke ukážu aj tiché oznámenia ostatných aplikácií. Rozsvietenie displeja pri oznámení a celoobrazovkové oznámenia na AOD sa týkajú iba oznámení s bežnou dôležitosťou, preto ich prehľad nespúšťa.

Nie je to Always-on displej. Android 15 nedáva aplikáciám rozhranie na kreslenie na AOD a Xiaomi „ostrov“/fokusové oznámenia povoľuje iba aplikáciám, ktoré schváli. Rovnaká 30-minútová úloha funguje aj so zapnutým prehľadom bez widgetu na ploche.

## Testy

Unit testy pokrývajú kalendárové zdroje, celodenné dátumy, formulár udalosti, časové pásma predpovede a plánovanie/deduplikáciu pripomenutí. Android testy overujú formuláre, parser/cache počasia, render widgetu a obsah oznámenia. Podrobnosti sú v [VERIFICATION.md](VERIFICATION.md).

```sh
./gradlew :app:assembleDebugAndroidTest
adb -s SERIAL install -r -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb -s SERIAL shell am instrument -w sk.marek.den.test/androidx.test.runner.AndroidJUnitRunner
```

Pred Android testami musí byť na vybranom zariadení nainštalované debug APK. Testy spúšťaj na určenom testovacom zariadení. Voliteľné testy pripnutia widgetu a zapnutia GPS sa bez výslovných instrumentation argumentov preskočia.

## Zdroje a licencie dát

- [Open-Meteo](https://open-meteo.com/en/docs): počasie, atribúcia CC BY 4.0; rešpektuj aktuálne podmienky služby.
- [name-day-calendar / Peter Knežek](https://github.com/peterknezek/name-day-calendar): meniny, MIT. Zdroj a licencia sú v `app/src/main/assets/`. Dataset obsahuje 361 dátumov; pri chýbajúcom zázname sa zobrazí „Dnes bez menín“.
- `scripts/fetch-namedays.py` obnoví dataset z verejného zdroja; nie je potrebný pri bežnom zostavení.
