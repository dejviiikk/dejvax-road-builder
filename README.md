# Dejvax Road Builder — 0.1.0 ALPHA

**Automatic Road Construction · Minecraft Java 26.3 · Fabric**

Vyber povrchový blok začátku a konce, nastav parametry, zkontroluj náhled a potvrď
stavbu. Další vybrané body vytvoří jednoduchou lomenou trasu. Mod je určený pro
stavitele map v Creative režimu. Editor vyžaduje oprávnění operátora úrovně 2.

## Instalace

1. Nainstaluj Minecraft Java **26.3** a **Fabric Loader 0.20.1 nebo novější**.
2. Do složky `mods` vlož **Fabric API 0.170.0+26.3** a
   `dejvax-road-builder-0.1.0-alpha.jar` z tohoto projektu.
3. Použij **Java 25 nebo novější**. Na multiplayeru musí být mod i Fabric API
   na serveru a všech připojených klientech.
4. Otevři Creative svět s povolenými příkazy; na serveru potřebuješ OP úrovně 2.

JAR je v `build/libs` po úspěšném sestavení. Soubor s koncovkou `-sources.jar`
obsahuje zdrojové kódy a do hry nepatří.

## Rychlý začátek

1. Napiš `/road`. V chatu se otevře klikací editor.
2. Klikni na **Nástroj** nebo použij `/road tool`.
3. S nástrojem v ruce klikni pravým tlačítkem na **povrchový blok** začátku a
   potom konce silnice. Povrch vozovky nahradí právě tuto vrstvu bloků.
4. Pro lomenou trasu přidej další body ve stejné výšce. **Shift + pravé kliknutí**
   na blok otevře editor bez přidání bodu.
5. Vyber předvolbu a uprav šířku, pruhy, chodníky, asfalt a barvu značení.
6. Klikni na **NÁHLED**. Barevné částice zobrazí vzorky budoucího povrchu po dobu
   30 sekund, do vzdálenosti 96 bloků od hráče. Svět se tím nemění.
7. Klikni na **POSTAVIT**. Mod provede nejvýše 512 změn za tick.
8. **Vrátit stavbu** obnoví poslední provedené změny z aktuální herní relace.
   Bloky, které mezitím někdo změnil, přeskočí.

Po změně nastavení nebo bodů je nutné náhled zopakovat. Pokud se před stavbou
změní svět, mod kontroly zopakuje. V jeden okamžik probíhá na serveru jedna
stavební nebo vratná operace.

## Obsah

- 3 odstíny asfaltu: tmavý, běžný a světlý.
- Bílé a žluté směrové značení pro každý odstín asfaltu — dalších 6 bloků.
- Obrubník, chodníkové dlaždice, krajnice a silniční vpusť.
- Celkem **13 stavebních bloků a nástroj Silniční editor**.
- Bílé nebo žluté přerušované dělení jízdních pruhů; volba vypnutí značení.
- Silniční vpusti po 16 blocích u komunikací s chodníky.
- České a anglické názvy předmětů. Editor a jeho zprávy jsou v češtině.
- Bloky najdeš v Creative nabídce stavebních bloků, nástroj mezi nástroji.
  Bloky lze také získat v kameníku z kamene. Nástroj má recept: železný ingot
  a pod ním dvě tyčky v jednom sloupci.

| Předvolba | Vozovka | Pruhy | Chodník na každé straně | Asfalt |
| --- | ---: | ---: | ---: | --- |
| Úzká vesnická silnice (`village`) | 5 | 2 | 0 | Běžný |
| Městská jednosměrka (`one_way`) | 5 | 1 | 2 | Tmavý |
| Běžná městská komunikace (`city`) | 9 | 2 | 3 | Tmavý |
| Dvouproudá silnice (`two_lane`) | 7 | 2 | 0 | Běžný |
| Obytná ulice (`residential`) | 5 | 1 | 2 | Světlý |

Šířka vozovky zahrnuje jen asfalt. Obruby a chodníky se přidávají na obou
stranách: vozovka + 2× obruba + 2× šířka chodníku. Bez chodníku vznikne místo
obrub a chodníků jednobloková krajnice na každé straně. Předvolba obytné ulice
má značení vypnuté. Jednosměrnost je stavební předvolba, nevynucuje směr pohybu.

## Příkazy

| Příkaz | Význam |
| --- | --- |
| `/road` | Klikací editor v chatu |
| `/road tool` | Vydá výběrový nástroj |
| `/road point <x> <y> <z>` | Přidá bod; podporuje také relativní souřadnice |
| `/road back` | Odebere poslední bod |
| `/road clear` | Vymaže trasu; zachová nastavení a dostupné vrácení stavby |
| `/road preset <typ>` | Použije jednu z pěti předvoleb |
| `/road width <3–21>` | Šířka vozovky v blocích |
| `/road lanes <1–4>` | Počet pruhů; každý potřebuje nejméně 2 bloky |
| `/road sidewalk <0–6>` | Šířka chodníku na každé straně |
| `/road material <dark/standard/light>` | Odstín asfaltu |
| `/road marking <white/yellow/none>` | Barva dělicích čar |
| `/road preview` | Náhled a předběžná kontrola trasy |
| `/road build` | Potvrzení aktuálního náhledu |
| `/road undo` | Vrácení poslední stavby v této relaci |

## Rozsah ALPHA a práce se světem

- Rovné úseky a jednoduché lomené trasy: **2–16 bodů**, celková délka nejvýše
  **512 bloků**, nejvýše **40 000 povrchových bloků**.
- Všechny body musí být ve stejné výšce a dimenzi. Zatáčky jsou blokové,
  bez oblouků nebo automatických křižovatek. Diagonální silnice mají přirozeně
  schodovitý okraj a značení se orientuje podle převládající osy segmentu.
- Mod nahrazuje povrchovou vrstvu v celé šířce. **Běžné bloky v této vrstvě
  mohou být nahrazeny**, proto náhled kontroluj a pracuj s kopií důležité mapy.
- Nad povrchem kontroluje 3 bloky průjezdné výšky. Odstraní jen nahraditelné
  rostliny, pevné překážky odmítne. Neprovádí zemní práce, tunely, mosty,
  výškové přechody ani doplnění podloží.
- Nezasahuje do nenačtených chunků, za hranice světa, do kapalin, nezničitelných
  bloků a bloků s daty (například truhly). Respektuje vestavěnou ochranu spawnu
  a `mayInteract`. Integrace s claim/protection mody není součástí ALPHA.
- Během dávkované stavby přeskočí mezitím upravené nebo nepřístupné bloky.
  Přerušená stavba může zůstat částečná; dokončené změny lze vrátit, dokud je
  hráč připojený. Ztráta Creative nebo změna dimenze operaci zastaví.
- Výběr, nastavení i historie vrácení jsou pouze v paměti. Odpojení hráče nebo
  restart serveru je smaže; další stavba nahradí předchozí historii vrácení.
- Náhled je omezený na nejvýše 400 částic na obnovu. Zobrazí rozložení povrchu,
  není to průhledný render všech budoucích bloků.

## Sestavení a ověření

Vyžaduje JDK 25. Gradle Wrapper je součástí repozitáře.

```powershell
.\gradlew.bat build
```

Pokud systémové `JAVA_HOME` ukazuje na starší JDK, ale `java` na PATH je Java 25,
použij pomocný skript:

```powershell
powershell -ExecutionPolicy Bypass -File scripts/build.ps1
```

`build` spustí JUnit testy geometrie i integrační Fabric GameTests v odděleném
testovacím světě. Konfigurace testovacího serveru přijímá Minecraft EULA
(`eula = true`). Testovací mod se nepřibaluje do distribučního JARu.

```powershell
python scripts/generate_assets.py
python scripts/verify_assets.py
```

První skript reprodukovatelně vytváří originální pixelové textury a JSON
definice; druhý ověří jejich vazby a obsah distribučního JARu. Žádné herní
soubory, světy ani závislosti se neukládají do Gitu. Projekt nemá GitHub Actions.

## Distribuce

Soukromý repozitář: https://github.com/dejviiikk/dejvax-road-builder

Podklady pro budoucí stránku na CurseForge jsou v `docs/curseforge-description.md`.
Projekt na CurseForge se tímto automaticky nezakládá ani nepublikuje.

Copyright © 2026 Dejvax. Všechna práva vyhrazena.
