# Easy Automatic Roads — 0.5.1 BETA

Minecraft Java 26.3 · Fabric Loader 0.20.1+ · Fabric API 0.170.0+26.3 · Java 25.

## Použití

1. V Creative otevři kategorii **Dejvax Road Builder** a vezmi **Automatic Road Builder Tool**.
2. Pravým tlačítkem na vzduch nebo blok otevři menu. Výchozí oblast je **512 × 512**
   kolem aktuální pozice hráče. Není potřeba označovat body.
3. Zvol **Analyzovat okolí**. Menu postupně ukazuje sken a mapu oblasti.
4. Zkontroluj původní silnice a zlatou síť na mapě. **Zobrazit návrh ve světě** zavře
   menu a ponechá průhledné modely vozovky, chodníků a obrub. Zobrazuje se pouze aktivní
   plán, bez obrysů každého bloku. **Jiný návrh** znovu analyzuje okolí s jiným seedem.
5. **Postavit silnice → Potvrdit** zahájí dávkové pokládání vozovky, značení,
   obrubníků a chodníků. **Zrušit / vrátit stavbu** rozpracovanou stavbu vrátí.
6. **Doplňková nastavení** obsahují velikost **128 / 256 / 512**, materiál asfaltu
   **tmavý / standardní / světlý**, načítání chunků a **Historii staveb** s potvrzením
   akcí **Undo / Redo**. Změna velikosti nebo materiálu zruší starý návrh; spusť novou analýzu.

Automatické funkce vyžadují Creative a oprávnění operátora úrovně 2, případně
vlastníka singleplayeru. Ruční Road Design Tool a jeho projekty fungují dál v Survival bez OP.
Není potřeba žádný příkaz, City Planner ani AI služba.

## Co první beta umí a co vynechá

Sken čte výškovou mapu, okolní sklony, tekutiny, bloky, prostor nad terénem a šest
vrstev podpěry. Rozlišuje volnou půdu, vozovku, vodu, překážky, svahy a neznámé
chunky. Barvy a počty v menu vysvětlují, proč část oblasti není využitá.

Lokální grafový algoritmus začne u blízké rozpoznané vozovky, nebo u volné plochy
poblíž hráče. Ověří celé koridory včetně okrajů, vybere až osm navazujících úseků
a předá je `AdvancedRoadPlanner.network` se společnými typy `RoadPlanner`.
Sjednocený půdorys odstraňuje vnitřní obruby v křižovatkách. Každý nový návrh používá
jiný seed. Pole 512 × 512 je analyzovaná oblast, nikoli příslib jejího úplného zastavění.

- První beta je určená pro volný rovný a mírně členitý terén. Sleduje výšku stávajícího
  povrchu bez výkopů a násypů; připouští nejvýše jeden blok převýšení v osmi blocích
  podél koridoru a jeden blok napříč jeho okolím.
- Používá konzervativní seznam půdních povrchů a podpěr. Odkrytý kámen, střechy,
  zdi, stromy, jiné výrobní bloky, dutiny pod povrchem a překážky nad vozovkou vynechá.
  Neupravuje domy, neodstraňuje stavební překážky a nevytváří mosty ani tunely.
  Krátkou trávu a malé kapradí nad povrchem smí odstranit; jejich přesné původní
  stavy zahrne do historie a při Undo obnoví až po obnovení půdy.
- Rozpoznává silniční bloky tohoto modu. Existující vozovka včetně značení se zachová
  přesně; obruby a chodníky lze připojením nové ulice změnit v místě napojení.
  Nově rozpoznává i plné rovné pásy černého a šedého vanilla betonu: šířka 3–9,
  délka nejméně 24 a alespoň čtyřnásobek šířky, stejná výška a průchozí okolní půda
  na obou dlouhých stranách. Kontroluje i šest vrstev podpěry a prostor nad povrchem.
  Tyto vozovky zachovává, nepřemalovává je modovým asfaltem. Izolované bloky, čtverce,
  nerovné či neúplné pásy, střechy a nejasná napojení zůstávají fialově **nejisté**
  a nesmí se přepsat. Rozpoznávání složitých vanilla křižovatek a silnic z jiných
  modů tato základní podpora neslibuje.
- Neznámé chunky jsou šedé a nikdy se nevyhodnotí jako prázdné. **Načíst další chunky**
  vyžaduje samostatné potvrzení; může také vygenerovat dosud nevytvořenou část světa.
  Načítá se asynchronně po jednom chunku, s dočasnými tickety, které se po zrušení,
  dokončení, odpojení nebo vypnutí uvolní. Oblast může zahrnovat až 1089 chunků.
- Při nenačteném chunku během změn se stavba zastaví a začne rollback; rollback čeká,
  dokud není chunk dostupný. Přesuň se blíž nebo potvrď načtení v menu.
- Mapa má rozlišení 64 × 64; prostorový náhled zobrazuje přesné bloky v dosahu
  64 bloků stejně jako ruční Studio. Přehled celé sítě zůstává na mapě.

## Historie a bezpečnost změn

Ruční projekty zůstávají v `dejvax-road-builder/projects.json`. Automatická historie
má samostatný soubor `dejvax-road-builder/automatic-history.json` ve světě.
Obsahuje přesné původní i cílové stavy a vlastníka každé stavby; nic se neposílá do cloudu.
Historie má bezpečný limit 64 staveb / 500 000 blokových záznamů na svět. Po dosažení
limitu další stavbu odmítne, místo aby smazala obnovitelné záznamy.

Před první změnou vznikne synchronizovaný a atomicky nahrazený zápis záměru.
Změny probíhají jen na serveru, nejvýše 128 bloků a přibližně 2 ms práce za tick.
Před každou změnou se znovu ověří načtení chunku, přesný původní stav, volný prostor,
podpěra, světová hranice a oprávnění. Ve světě probíhá vždy nejvýše jedna transakce.
Sken má limit 512 sloupců / přibližně 2 ms na úlohu a tick, nejvýše dvě úlohy za tick.
Geometrie běží na vedlejším vlákně nad kopií dat, bez přístupu ke světu.

Po zrušení, odpojení nebo ztrátě oprávnění se rozpracovaná stavba vrací.
Po novém spuštění se nedokončené záměry rovněž vracejí dávkovaně. Obnova používá
porovnání přesných stavů a zachová mezitím provedené cizí změny. Takový záznam dostane
stav **Konflikt**; Undo lze zopakovat po vyřešení překážky. Redo je dostupné pouze pro
úplně vrácenou stavbu a znovu ověřuje původní terén. Chybná nebo neuložitelná historie
automatické změny vypne a původní soubor zachová.

Minecraft neukládá autorství obyčejných bloků. Ručně vytvořený terén ze stejných
půdních bloků nelze obecně rozeznat od přírodního terénu. Před potvrzením vždy zkontroluj
mapu a přesný náhled, zejména u terénních úprav. Běžné stavební materiály a odkrytý
kámen tato beta nepřepisuje.

## English quick start

Use the **Automatic Road Builder Tool** from the existing creative tab. Right-click,
then **Analyze surroundings** (512 × 512 by default). No start, end or waypoint
selection is needed. Inspect the map, then choose **Build roads**, **Show proposal in
world** or **Another proposal**. **Additional settings** holds area size, asphalt material,
chunk loading and **Build history**, with confirmation for construction, Undo and Redo. History
provides per-owner Undo and Redo. Automatic features require Creative and operator level
2, or the singleplayer owner. The existing Survival manual workflow and updater remain.

This beta deliberately skips water, structures, exposed rock, unknown chunks and steep
terrain. It builds up to eight connected local street segments, preserving existing mod
carriageways and conservative flat vanilla black/gray concrete strips, while ambiguous
black surfaces remain protected and marked uncertain. Chunk loading/generation requires a
separate explicit confirmation. Server changes are bounded and journaled; interrupted
construction is rolled back, and external edits are preserved as conflicts.
