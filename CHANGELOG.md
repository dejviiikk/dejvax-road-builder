# Changelog

## 0.5.0 BETA — 2026-12-28

Automatic Road Builder.

- Nový samostatný kreativní nástroj a CZ/EN menu bez označování bodů.
- Oblast 128 / 256 / 512; výchozí 512 × 512 kolem hráče.
- Postupný sken výšky, sklonu, tekutin, silnic, překážek a volných ploch.
- Lokální propojený graf s napojením na existující modovou vozovku přes RoadPlanner / AdvancedRoadPlanner.
- Mapa terénu a sítě, prostorový náhled, jiný návrh a ruční stavba podle náhledu.
- Potvrzená automatická stavba asfaltu, obrub, chodníků a značení v serverových dávkách.
- Creative + OP 2 / singleplayer vlastník; vlastní trvalá historie, Undo/Redo, zrušení a rollback.
- Atomický zápis záměru před změnou, obnova přerušené stavby, zachování cizích změn bloků.
- Neznámé chunky se nikdy nepovažují za prázdné; asynchronní načítání až po samostatném potvrzení.
- Konzervativní vynechání vody, stavebních překážek, odkrytého kamene, dutin a složitých svahů.
- Původní ruční projekty a Survival, 24 bloků, updater a kreativní kategorie zachované.
- Nové jednotkové a skutečné klientské testy celého průchodu včetně obnovy historie.


## 0.4.1 BETA — 2026-12-27

Update Checker & Creative Inventory.

- Vlastní FabricCreativeModeTab Dejvax Road Builder podle reference Road Signs.
- Nástroj a všech 24 bloků v logickém pořadí; odstranění vkládání do vanilla kategorií.
- Zachované globální vyhledávání, registry ID, recepty, bloky i uložené plány.
- Klientská kontrola aktualizací přes Dejvax API na vedlejším vlákně s timeoutem a limitem odpovědi.
- Porovnání skutečné nainstalované verze a kompatibility Minecraft/Fabric Loader/prostředí.
- Nejvýše jedno chatové upozornění za spuštění, odkazy Download/Changelog přes Minecraft OPEN_URL.
- Ruční kontrola a trvalé vypnutí upozornění v grafickém Studiu; CZ/EN lokalizace.
- Žádná automatická instalace, přepisování JAR ani závislost stavění na dostupnosti internetu.


## 0.4.0 BETA — 2026-12-27

Road Building Studio.

- Road Design Tool se zachovaným ID původního předmětu a grafickým seznamem plánů.
- Výběr začátku, konce a průjezdních bodů přímo ve světě.
- Nastavení rozměrů, geometrie a vyhledávatelný výběr blokových materiálů v GUI.
- Uložení návrhu trasy pro další úpravy; přejmenování, pauza, skrytí a potvrzené odstranění.
- Filtry celého plánu, chybějících a chybných bloků; soupis materiálů a postup v menu.
- Kompatibilní migrace formátu 1 na 2 se zachováním všech šablon a původní zálohy.
- Přesné náhrady materiálů starších plánů, které neobsahují původní body trasy.
- Odstranění automatické stavby, zemních prací a undo; editor pouze plánuje.
- Serverová kontrola vlastníka a materiálů, oddělené klientské GUI a omezené pakety.


## 0.3.0 BETA — 2026-12-27

Manual Construction Mode.

- Hlavní postup je ruční stavba podle uložené prostorové šablony; dostupná i v Survival bez OP.
- Trvalé modely chybějících bloků, krytí 5–90 %, diagnostika chybných stavů a překážek.
- HUD se zaměřeným blokem, průběžný souhrn dokončení a dokončené úseky 16×16 sloupců.
- Vanilla a modová paleta materiálů; úplný soupis celkových a zbývajících blokových pozic.
- Více vlastních projektů, výběr/viditelnost/krytí uložené ve světě a automatická synchronizace.
- Verzionovaný soubor projektů s limity a zachováním poškozeného nebo neznámého vstupu.
- Klientské renderování oddělené od serverové části; stránkovaná synchronizace a dávkové počítání.
- Původní geometrie a bloky zachované; automatická stavba zůstává Creative + OP volbou.

## 0.2.0 ALPHA — 2026-12-27

Advanced Roads and Intersections.

- Společný výpočet vozovek, vnějších hranic a značení pro křižovatky.
- T, X a kruhové objezdy s automatickým rozmístěním nebo vlastními rameny.
- Zaoblené zatáčky, výškové profily, procentní sklon a kontrola maximálního sklonu.
- Postupné změny šířky a odbočovací pruhy s náběhem a směrovými šipkami.
- Přechody a stopčáry pro pravostranný provoz, ostrůvky a dělicí pásy.
- Sjednocená síť uložených tras a řízený import existující rovné silnice.
- Doplnění podloží, omezené zemní práce a kontrola změn od posledního náhledu.
- 11 nových stavebních bloků, celkem 24; zachované identifikátory všech bloků 0.1.0.
- Rozšířený český editor, dokumentace a automatické testy.

Zůstává Minecraft 26.3 / Fabric, Java 25. Grafický klient nebyl při automatickém
ověření spuštěn. Podrobný rozsah a limity jsou uvedené v README.

## 0.1.0 ALPHA — 2026-12-27

Automatic Road Construction.

- První výběrový nástroj a klikací editor, pět typů komunikací.
- Rovné a lomené úseky v jedné výšce, částicový náhled, dávkovaná stavba a Undo.
- Tři asfalty, bílé a žluté značení, obruba, chodník, krajnice a vpusť.
