# Overenie

## 0.17.0 — nový vzhľad widgetu a tichý prehľad

- Widget má nový tmavý vzhľad v troch variantoch (plný, stredný, malý 4 × 2). Panel vypĺňa celú bunku launchera; existujúci 4 × 4 widget na Xiaomi 13 Lite (asi 353 dp) používa plné rozloženie s obsahom 319 dp, teda rovnakú plochu ako 0.16. Google a Outlook udalosti sú v jednom zozname; rotácia, šípky a tlačidlá obnovy/nastavení sú odstránené.
- Prehľad dňa používa nový kanál `day_overview_quiet` s nízkou dôležitosťou (IMPORTANCE_LOW, bez zvuku a vibrácií), starý kanál `day_overview` (IMPORTANCE_DEFAULT) sa zmaže. Oznámenie sa odošle iba pri zmene obsahu (kľúč obsahu v extras). Malá ikona je bitmapa s teplotou, nemá akčné tlačidlá. Xiaomi fokusové oznámenie/ostrov sa nepoužíva: podľa dokumentácie Xiaomi vyžaduje schválenie aplikácie.
- 40 unit testov, zostavenie aplikácie aj testovacieho APK a Android lint prešli (lint: iba upozornenia).
- Na dočasnom emulátore Android 14 (1080 × 2400, AVD spustený len na čítanie) prešlo 5 Android testov Deň a prehľadu, 2 voliteľné sa podľa zámeru preskočili. Test opakovaného odoslania prešiel 3× po sebe. Render sa skontroloval pri 250 × 160, 350 × 160, 250 × 236, 350 × 260, 250 × 320, 350 × 320, 350 × 353 a 392 × 353 dp, aj s −12 °C a dlhým názvom mesta, pri veľkosti písma 100 %, 110 % (nastavenie telefónu) a 130 %. Test okrem presahu mimo widget kontroluje aj presah z rodiča a orezanie textu vo vlastnom poli.
- Aktualizácia 0.17.0/code 17 sa nainštalovala na Xiaomi 13 Lite (HyperOS 3, Android 15) so zhodným podpisom a zachovaním údajov. Systém ukázal oznámenie v novom kanáli s importance 2, bitmapovou ikonou a starý kanál ako zmazaný. Pri vypnutom displeji (Dozing) ani aktualizácia, ani vynútená úloha 811 s novým počasím displej nezobudili a nezmenené oznámenie sa znova neodoslalo. Widget na ploche sa pri tom obnovil.
- Na ploche telefónu boli v prvej inštalácii orezané spodky teplôt v predpovedi (pevná výška 63 dp pri písme 110 %). Predpoveď má teraz výšku podľa obsahu a teploty sa v prípade potreby zmenšia do jedného riadku; oprava je nainštalovaná.
- Stavy telefónu na Xiaomi 13 Lite (čas telefónu; displej meraný cez `screen_toggled`, `mWakefulness`, `mLastWakeTime`, odoslanie cez `mUpdateTimeMs` záznamu oznámenia, obnova widgetu cez log launchera `updateAppWidget: 36`):
  - Výpadok siete (Wi-Fi aj dáta vypnuté) + vynútená úloha 811: widget sa prekreslil s uloženým počasím, nové počasie sa nenačítalo, oznámenie sa znova neodoslalo. Po zapnutí siete a obnove sa počasie načítalo, sieť je vrátená (wifi_on=1, mobile_data=1).
  - Vypnutý a zamknutý displej + obnova: teplota sa zmenila z 9° na 8°, oznámenie sa podľa zámeru odoslalo znova, displej ostal vypnutý (žiadna zmena `screen_toggled`).
  - Úplne nové odoslanie pri vypnutom displeji (oznámenie odložené cez `cmd notification snooze`, systém ho vrátil): displej ostal vypnutý. Rovnako po inštalácii aktualizácie o 22:06 pri vypnutom displeji.
  - Vynútený hlboký spánok (`deviceidle force-idle`) + obnova: počasie sa načítalo, oznámenie nezmenené sa neodoslalo, displej ostal vypnutý; potom `unforce`, stav ACTIVE.
  - Rozsvietenie na zamknutú obrazovku: widget sa obnovil (kalendár), čerstvé počasie sa nesťahovalo znova, oznámenie sa neodoslalo.
  - Záznam HyperOS `NotificationAlertLogger` od reštartu o 20:46: všetkých 32 rozhodnutí bolo `wakeUp:f` vrátane prehľadu.
  - Zistenie: tiché oznámenie sa na zamknutej obrazovke nezobrazuje. SystemUI má `hideSilentNotificationsOnLockscreen=true` a prehľad vyradí `KeyguardCoordinator`. Stavový riadok HyperOS ukazuje ikonu aplikácie, nie bitmapu s teplotou; texty v appke a README sú opravené.
  - Na želanie používateľa je na telefóne zapnuté `settings put secure lock_screen_show_silent_notifications 1` (predtým nenastavené, teda skryté; vrátenie: hodnota 0). SystemUI potom hlási `hideSilentNotificationsOnLockscreen=false` a prehľad sa na zamknutej obrazovke zobrazí: „8° · Polooblačno · Bratislava / Po 9:00 Production Planning · budík po 05:30“ (screenshot 0,8–2,4 s po rozsvietení, ešte zamknuté).
  - S týmto nastavením znova: nové odoslanie pri vypnutom displeji (snooze) + obnova, displej ostal vypnutý, HyperOS `wakeUp:f`.
  - Ak používateľ prehľad potiahnutím zruší (Android 14+ to pri trvalých oznámeniach dovolí), aplikácia ho pošle znova pri najbližšom rozsvietení alebo obnove. Po aktualizácii aplikácie sa v rovnakej milisekunde odoslali dve rovnaké oznámenia (dve súbežné obnovy pri štarte); displej nezobudili.
- Na telefóne sa Android testy nespustili: inštaláciu testovacieho APK pri zamknutom telefóne Xiaomi zrušil (`INSTALL_FAILED_USER_RESTRICTED`). Opravený widget je na ploche telefónu skontrolovaný screenshotom: teploty predpovede, hodiny, dátum s meninami, budík a dve Outlook udalosti sú celé a čitateľné.

## 0.16.0 — kontrola udalostí priamo vo widgete

- Vo všetkých troch veľkostiach widgetu je v hornom paneli samostatná ikona kalendára s fajkou. Má vlastný broadcast a načíta kalendárové udalosti bez čakania na GPS alebo sieťovú požiadavku počasia. Po dokončení zobrazí potvrdenie alebo chybu čítania/povolenia. Čas poslednej kontroly je súčasťou popisu pre prístupnosť.
- Tlačidlo číta Calendar Provider v mobile; nepredstiera vynútenie cloudovej synchronizácie Google/Outlook. Existujúca obnova počasia aj nastavenia zostávajú samostatne dostupné.
- Zostavenie aplikácie a testovacieho APK, 29 unit testov a Android lint prešli. Aktualizácia 0.16.0/code 16 sa nainštalovala na pripojený Xiaomi so zachovaním údajov.
- Na emulátore s Androidom 14 prešlo 7 cielených Android testov: päť testov automatickej obnovy (posledná známa poloha, chýbajúca prvotná poloha, vypnuté počasie/odobraté oprávnenie, chyba siete/zrušenie, trvalé plánovanie bez resetu) a dva testy nového tlačidla a rozloženia. Render sa overil pri 250 × 250, 350 × 250, 250 × 320, 350 × 320 a 350 × 360 dp; tlačidlo má vlastnú klikaciu oblasť vedľa obnovy počasia a nastavení.

## 0.15.0 — automatická obnova počasia

- Widget už nečaká na 30-minútové broadcasty launchera. Spoločná sieťová úloha 811 je periodická, trvalá a obsluhuje widget aj samostatný lockscreen prehľad. Ručná obnova používa úlohu 812. Starý samostatný časovač 814 sa odstráni; prekreslenie existujúcu pravidelnú úlohu nepreplánuje.
- Pri chýbajúcom GPS fixe alebo nepovolenej polohe na pozadí sa nové počasie stiahne pre posledné známe miesto. Bez prvotnej polohy, pri vypnutom počasí alebo odobratom povolení sa požiadavka na uložené miesto nevykoná. Chyba siete zachová cache; zrušenie úlohy sa neskrýva ako chyba siete.
- Zostavenie aplikácie aj testovacieho APK, všetkých 29 unit testov a Android lint prešli. Lint má existujúce upozornenia, bez chýb.
- Verzia 0.15.0/code 15 bola nainštalovaná ako aktualizácia na Xiaomi 13 Lite s Androidom 15; zhodný podpis zachoval nastavenia aj existujúci widget. Systém potvrdil periodickú 30-minútovú úlohu s príznakom PERSISTED a požiadavkou na sieť.
- Po návrate na plochu a ukončení procesu cez `am kill` bola systémová úloha spustená cez `cmd jobscheduler run -f`. Bez otvorenia aktivity znovu vytvorila proces a uložila novšie počasie; pravidelná úloha zostala naplánovaná. Ide o vynútený test systémovej cesty, nie o dlhodobý test prirodzených 30-minútových behov, reštartu alebo Doze.
- Inštaláciu pomocného testovacieho APK telefón odmietol s `INSTALL_FAILED_USER_RESTRICTED`. Prevádzkové snímky, cache, osobné údaje a podpisové kľúče zostávajú mimo repozitára.

## 0.14.0 — zmenšenie rezervovaného priestoru

- Predvolený rozmer je 4 × 4 bunky, minHeight aj minResizeHeight sú 250 dp. Launcher pôvodne rezervoval päť riadkov aj pri nižšom obsahu. Samotný limit 320 dp na tomto Xiaomi stále neumožnil zmenšenie; finálny limit 250 dp ho umožnil.
- Tri rozloženia sa vyberajú podľa výšky oznámenej hostiteľom, osobitne pre každý widget. Menšie varianty znižujú výšku horného panelu, hodín a predpovede; kalendáre zachovávajú ovládanie a 48 dp riadky. Čiastočný posun udalostí používa rovnaký variant ako plná aktualizácia. Po zmene veľkosti sa rozloženie obnoví.
- Zostavenie aplikácie, testovacieho APK a lint prešli. Na Xiaomi 13 Lite prešli dva Android testy: render pri 250 × 250, 350 × 250, 250 × 320, 350 × 320 a 350 × 360 dp bez presahu kontrolovaných prvkov a s oddelenými klikacími oblasťami; nezávislý a idempotentný ručný posun kalendárov. Unit testy sa pri tejto úprave rozloženia neopakovali.
- Aktualizácia 0.14.0/code 14 bola nainštalovaná. Existujúci widget bol na hlavnej ploche skutočne zmenšený o jednu bunku na výšku: rezervovaná výška klesla z 1226 na 971 px. Panel obsahu zostal vysoký 953 px, takže plné hodiny a ikony zostávajú bez zmenšenia; prázdny rezervovaný pás klesol z 273 na 18 px.
- Rozmer aj obsah zostali správne po odchode na susednú plochu a návrate. Widget sa nemusel odstrániť ani znovu pridávať. Testovacie snímky, logy a osobné údaje zostávajú lokálne.
- K prepočtu buniek a adaptívnym variantom: [Xiaomi FAQ](https://dev.mi.com/xiaomihyperos/documentation/detail?pId=1591), [odporúčania Xiaomi](https://dev.mi.com/xiaomihyperos/documentation/detail?pId=1585), [Android flexible widget layouts](https://developer.android.com/develop/ui/views/appwidgets/layouts).

## 0.13.0 — šípky na ručné prepínanie

- Pri viacerých udalostiach sa pri názve kalendára zobrazia šípky predchádzajúca/nasledujúca. Posun cyklí medzi prvou a poslednou udalosťou. Jediná udalosť a prázdny deň šípky skryjú; automatický 8-sekundový cyklus zostáva zapnutý.
- Každý snímok má vlastný cieľ posunu. Broadcast identifikuje kalendár aj konkrétny widget; aktualizuje iba príslušný ViewFlipper cez čiastočnú aktualizáciu s explicitným indexom. Google a Outlook majú odlišné ID flippera. Po štarte procesu sa posun vykoná po úvodnej obnove, aby sa nestratil.
- Zostavenie, lint a 29 unit testov prešli. Nový test pokrýva oba smery, prechod cez okraje a prázdny/jediný záznam.
- Na Xiaomi 13 Lite prešli tri Android testy: render so šípkami pri 250 × 360 a 350 × 360 dp, automatické striedanie a zastavenie pri jednom zázname, samostatný ručný posun dvoch kalendárov a opakované použitie rovnakého indexu bez ďalšieho posunu.
- Verzia 0.13.0/code 13 nainštalovaná a vizuálne skontrolovaná. Na reálnej ploche overené kliknutia v oboch smeroch; po bezpečnom ukončení procesu aplikácie ďalšia šípka znovu spustila proces a zobrazila požadovaný index. Pri automatickom prechode môže snímok medzitým zmeniť index; automatický časovač sa šípkou nevypína.
- Osobné snímky a prevádzkové logy zostávajú v ignorovaných lokálnych artefaktoch.

## 0.12.0 — striedanie udalostí v kalendároch

- Každý kalendárový riadok samostatne strieda všetky udalosti počítané pre zobrazený deň v intervale 8 sekúnd. Začína najbližším časovaným stretnutím a zahŕňa aj celodenné a už skončené udalosti. Názov, čas, poradie a kliknutie na detail patria vždy rovnakému snímku.
- Pre viac udalostí sa používajú vnorené RemoteViews vo ViewFlipper. Pri jednej alebo žiadnej udalosti zostáva obyčajný statický riadok bez časovača. Striedanie nevyžaduje nové čítanie kalendára, GPS, sieť, službu ani budenie aplikácie; časovač riadi zobrazenie v launcheri. Obnova údajov zostaví nový cyklus.
- Zostavenie, lint a 28 unit testov prešli. Nový test overuje poradie, všetky započítané udalosti, oddelenie zdrojov a dátumov, deduplikáciu a stav pri chybe.
- Verzia 0.12.0/code 12 nainštalovaná na Xiaomi 13 Lite. Dva Android testy prešli: render pri 250 × 360 a 350 × 360 dp a skutočné automatické prepnutie po 8 sekundách vrátane názvu, času, poradia a odstránenia ViewFlipper pri zmene na jednu udalosť.
- Na skutočnej ploche overená zmena indexu 1/3 na 3/3 a prechod z časovanej na celodennú udalosť. Kliknutie na posledný snímok otvorilo presne zobrazenú udalosť. Pravá strana Outlooku stále otvorila vybraný deň priamo v Outlooku.
- Snímky, osobné názvy a testovacie logy zostávajú lokálne. Pri zmene údajov alebo obnove widgetu sa poradie začína od prvého snímku.

## 0.11.0 — jednotné ovládanie hore

- Budík a meniny majú kompaktné stĺpce zarovnané vľavo, malé popisy a jemný oddeľovač. Obnova a nastavenia sú vedľa nich ako dvojica rovnako veľkých tlačidiel s vektorovými ikonami.
- Spodný riadok je odstránený; panel končí Outlook kalendárom. Informácia o poslednom počasí zostáva v popise tlačidla obnovy pre prístupnosť, zdroj dát a atribúcia sú tiež v nastaveniach aplikácie.
- Zostavenie aplikácie, testovacieho APK a lint prešli. Verzia 0.11.0/code 11 nainštalovaná na Xiaomi 13 Lite a vizuálne overená na existujúcom widgete. Nastavenia a budík sa otvorili cez presunuté horné prvky; overené aj stlačenie obnovy na ploche.
- Test rozloženia bol upravený na nové ID horného panelu. Inštaláciu pomocného testovacieho APK telefón odmietol (`INSTALL_FAILED_USER_RESTRICTED`), takže automatizovaný render pri dvoch šírkach sa v tejto verzii nespustil. Overenie prebehlo ručne na reálnom widgete; unit testy sa pri tejto úprave rozloženia neopakovali.

## 0.10.0 — väčší widget, počty udalostí a natívne kalendáre

- Budík a meniny presunuté úplne hore. Zväčšené hodiny, dátum, aktuálna teplota a ikona, ikony aj teploty šesťdňovej predpovede. Výška widgetu zvýšená z 290 na 360 dp; cieľový rozmer je 4 × 5 buniek. Dátum sa na úzkom widgete automaticky zmenší.
- Počítadlo pri každom zdroji zahŕňa všetky udalosti zobrazeného dňa, aj už skončené a celodenné. Časované stretnutie má prednosť pred celodennou udalosťou v ten istý deň. Počet zahŕňa iba kalendáre vybrané v Deň a rozlišuje zdroje; opakovaný záznam rovnakej inštancie nezapočíta dvakrát.
- Pravá časť a + používajú explicitný balík podľa riadku. Outlook podporu potvrdilo rozhranie nainštalovanej aplikácie: `ACTION_VIEW` s `time/epoch` otvorí dátum a `ACTION_INSERT` s `vnd.android.cursor.dir/event` otvorí natívny formulár. Google používa rovnaké operácie vo vlastnom balíku. Chýbajúca cieľová aplikácia sa ošetrí správou bez presmerovania na iný kalendár.
- 27 unit testov, zostavenie aplikácie a testovacieho APK aj lint prešli. Päť nových testov zahŕňa celodennú udalosť spolu so stretnutím, minulé udalosti, budúci deň, duplicitné inštancie, odlišné zdroje, polnočnú hranicu, viacdňovú udalosť a deň zmeny času.
- Na Xiaomi 13 Lite prešli dva Android testy: render pri 250 × 360 dp a 350 × 360 dp s oddelenými klikacími plochami a kontrola balíkov/dátumu/MIME typov natívnych odkazov. Nové rozloženie bolo vizuálne skontrolované aj na existujúcom widgete na ploche.
- Overené otvorenie správneho dňa v Google Kalendári aj Outlooku, vrátane iného než dnešného dňa v Outlooku, a natívne vytváranie udalosti v oboch aplikáciách. Pri kontrole sa žiadna udalosť neuložila.
- Detail na ľavej strane naďalej otvára Android provider ID cez Google Kalendár aj pre exportovanú Outlook udalosť. Nová požiadavka na priamy Outlook sa týka pravej časti a tlačidla +.
- Vzhľad a viditeľnosť kalendárov v otvorenom dni riadi natívna aplikácia. Test chýbajúcej cieľovej aplikácie sa na telefóne nevykonal. Osobné snímky, logy a údaje zostávajú v ignorovaných artefaktoch.

## 0.9.0 — samostatné otvorenie udalosti a dňa

- Ľavá časť Google aj Outlook riadku otvára detail zobrazenej udalosti. Pravá časť má oddelenú plochu s časom a označením „Celý deň ›“; otvára dátum udalosti cez Calendar Provider time URI s `VIEW=DAY`. Tlačidlo + zostáva samostatné.
- Bez udalosti je cieľom dnešný deň. Dátum celodennej udalosti sa číta v UTC, časovanej udalosti v miestnom pásme. Identita odkazu na detail rozlišuje začiatok opakovanej udalosti.
- Zostavenie, všetkých 22 unit testov a lint prešli. Dva nové testy pokrývajú miestny dátum, UTC celodenné udalosti a dnešok bez udalosti.
- Verzia 0.9.0/code 9 nainštalovaná ako aktualizácia na Xiaomi 13 Lite. Render test na telefóne prešiel pri 250 × 290 dp aj 350 × 290 dp vrátane oddelenia oblastí udalosť/deň/+.
- Skutočné kliknutia overili detail Google aj Outlook udalosti, dnešný aj nasledujúci deň v jednodennom zobrazení Google Calendar a otvorenie formulára cez +. Žiadna udalosť sa pri teste neukladala.
- Denné zobrazenie rešpektuje viditeľnosť kalendárov v Google Calendar; samotné otvorenie dňa nezapína skryté kalendáre. Náhradná kalendárová aplikácia pri chýbajúcom Google Calendar nebola testovaná.
- Formát časového odkazu je popísaný v [Android Calendar Provider](https://developer.android.com/identity/providers/calendar-provider).

## Funkčný základ 0.7.0

Pred oddelením bol rovnaký zdroj aplikácie overený na Xiaomi 13 Lite s Androidom 15:

- 20 unit testov, úspešné zostavenie a Android lint.
- Render widgetu pri 250 × 290 dp a 350 × 290 dp bez orezania kontrolovaných prvkov.
- Obsah tichého verejného oznámenia obsahuje Google aj Outlook, vynechá miestny kalendár.
- Widget na ploche zobrazuje dva kalendáre, predpoveď, čas, meniny a systémový budík.
- Prehľad je viditeľný na skutočnej zamknutej obrazovke po rozsvietení. Xiaomi zobrazovalo zbalený obsah; rozšírený obsah bol overený v objekte oznámenia.
- Otvorenie systémových Hodín a formulárov pre pridanie udalosti bolo overené. Skutočný zápis novej udalosti a následná synchronizácia na server neboli testované.
- Skúšobné pripomenutie sa doručilo aj po ukončení procesu aplikácie. Dlhodobé doručenie cez noc, po reštarte a v Doze nebolo overené.

Pri tomto oddelení sa prevádzkové screenshoty, osobné názvy udalostí, sériové čísla zariadení a lokálne logy neprenášajú do verejného repozitára.

## Samostatný projekt

Modul sa presunul z `:day` do štandardného `:app`. Identita `sk.marek.den`, Android komponenty a verzia 0.7.0/code 7 zostávajú rovnaké. Kopírovaný je iba modul Deň a spoločná konfigurácia nástrojov; finančná aplikácia nie je závislosťou projektu.

Overenie samostatného zostavenia a testov sa vykonáva príkazom `scripts/build.ps1`; zostavenie instrumentation APK cez `:app:assembleDebugAndroidTest`. Výsledky vznikajú v `app/build/` a zostavovacie artefakty v ignorovanom `artifacts/`.

Pri oddelení 14. 9. 2026 úspešne prešlo zostavenie z nového priečinka, všetkých 20 unit testov, lint aj zostavenie instrumentation APK. Všetkých 46 prenesených súborov modulu (zdroje, zdroje testov, resources, assets a modulový build súbor) bolo pred zápisom do Git porovnaných pomocou SHA256 s pôvodným modulom; boli zhodné. Testy na telefóne neboli znovu spúšťané, pretože kód aplikácie sa pri oddelení nemenil.

## 0.8.0 — otvorenie podrobnej predpovede

- Teplota, ikona počasia, mesto, popis počasia a celý pás predpovede otvárajú Windy.com. Hodiny naďalej otvárajú budíky a ozubené koliesko nastavenia Deň.
- Interná ForecastActivity skladá odkaz až pri kliknutí. Odovzdá dve desatinné miesta poslednej polohy počasia; pri vypnutom počasí, odobratom povolení alebo chýbajúcich/neplatných súradniciach otvorí hlavnú stránku. Chýbajúci prehliadač ošetrí správou bez pádu aplikácie.
- Zostavenie, všetkých 20 existujúcich unit testov a lint prešli. Verzia 0.8.0/code 8 nainštalovaná ako aktualizácia na testovací Xiaomi telefón.
- Reálne kliknutie na teplotu aj samostatné kliknutie na jeden deň pásu otvorilo predpoveď zodpovedajúcej lokality vo Firefoxe. Vizuálne overená viacdňová aj podrobná predpoveď s teplotou, dažďom a vetrom/modelom ECMWF. Voliteľná anonymná analytika na stránke bola odmietnutá.
- Fallback bez prehliadača a odobranie povolenia počas behu neboli testované na zariadení. Prevádzkové snímky a presná testovacia lokalita zostávajú v ignorovaných lokálnych artefaktoch.
- Formát odkazu vychádza z [oficiálnej dokumentácie Windy URL](https://community.windy.com/topic/77/windy-com-url-parameters/1).
