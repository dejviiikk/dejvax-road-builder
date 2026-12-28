# Dejvax Road Builder — 0.5.1 BETA

**Easy Automatic Roads · Minecraft Java 26.3 · Fabric · Java 25**

## Novinky 0.5.1 — Easy Automatic Roads

Samostatný **Automatic Road Builder Tool** najdeš v původní kreativní kategorii.
Pravým tlačítkem otevři menu a zvol **Analyzovat okolí**. Výchozí oblast je
**512 × 512** kolem hráče. Žádné body ani příkazy nejsou potřeba.

Mod postupně analyzuje načtený terén, vodu, sklony, stávající silnice a překážky.
Lokálně navrhne až osm propojených úseků, zobrazí mapu a přesný náhled ve světě.
Vyber **Postavit silnice**, **Zobrazit návrh ve světě** nebo **Jiný návrh**.
Náhled tvoří průhledné modely vozovky, chodníků a obrubníků bez masy obrysů;
zvýrazňuje se pouze aktivní plán. **Doplňková nastavení** obsahují velikost
128 / 256 / 512, tmavý / standardní / světlý asfalt, historii a načítání chunků.
Automatická stavba po potvrzení položí asfalt, obruby, chodníky a značení;
historie nabízí potvrzené Undo/Redo a bezpečný rollback.

Mapa rozlišuje původní silnice, nový návrh i nejisté povrchy. Souvislé rovné pásy
černého a šedého vanilla betonu rozpoznává podle geometrie a okolní půdy;
izolované bloky, čtvercové plochy, střechy a nejasné případy nepovažuje za silnice.
Rozpoznané vanilla vozovky zachovává v původním materiálu.

Automatické funkce vyžadují **Creative + OP 2** nebo vlastníka singleplayeru.
Neznámé chunky se vynechávají; další načítání vyžaduje samostatné potvrzení.
První beta upřednostňuje rovný a mírně členitý volný terén. Vodu, budovy, odkrytý
kámen, stromy a složité oblasti vynechá a ukáže důvod. Ručně upravenou půdu nelze
obecně odlišit od přírodního terénu, proto před stavbou zkontroluj náhled.

Původní ruční projekty, Survival, updater a kreativní kategorie zůstávají zachované.
Bez AI API a závislosti na City Planneru. [Návod, bezpečnost a omezení](docs/automatic-road-builder.md).

## Ruční Road Building Studio

Navrhni silnici přes grafické menu a postav ji ručně podle prostorové šablony.
Road Design Tool označuje body ve světě, Studio nastavuje rozměry a materiály
a náhled ukazuje přesné pozice potřebných bloků. Mod funguje v Survival bez OP.

## Novinky 0.4.1 — Update Checker & Creative Inventory

- Vlastní kreativní kategorie **Dejvax Road Builder** s ikonou tmavého asfaltu.
  Nejdřív Road Design Tool, potom asfalt, bílé/žluté značení, stopčáry, přechody,
  šipky, obruby, chodníky, krajnice, vpusti, ostrůvky a dělicí pásy. Obsahuje všech
  24 skutečně registrovaných bloků a nástroj. Vanilla kategorie už modové položky
  neobsahují; globální vyhledávání zůstává dostupné.
- Automatická kontrola kompatibilních aktualizací po připojení do světa, na pozadí,
  nejvýše jedno chatové upozornění za celé spuštění klientu včetně změn serveru/světa.
- Kontrola používá skutečnou verzi z metadat nainstalovaného modu a filtruje
  vydání podle Minecraftu, Fabric Loaderu a klientské kompatibility. Porovnává
  sémantické verze, včetně ALPHA/BETA, a ignoruje stejně stará či starší vydání.
- **Studio → Aktualizace** nabízí ruční kontrolu, vypnutí upozornění a klikatelné
  odkazy na stažení a seznam změn. Nové ovládání a zprávy mají CZ/EN lokalizaci.
- Nedostupný internet, timeout nebo chybné API nebrání hře ani práci se silnicemi.
  Aktualizace se vždy stahují a instalují ručně; mod nepřepisuje JAR.

Zdrojem metadat je https://dejvax-city-building.dejvax.workers.dev/api/updates.
Nastavení je klientské, v `config/dejvax-road-builder-client.json`:
`"updateNotifications": false` vypne automatické kontroly i jejich upozornění;
ruční kontrola ve Studiu funguje dál. Kontrola neposílá jméno hráče, server ani data
světa. Nová kategorie používá stejný postup FabricCreativeModeTab jako Road Signs.
Registry ID bloků a předmětu, recepty, svět i uložené projekty se v 0.4.1 nemění.

## Road Building Studio

- Hlavní menu se všemi vlastními plány, včetně skrytých a pozastavených.
- Road Design Tool: začátek, konec a až 14 průjezdních bodů.
- Šířka vozovky, počet pruhů a samostatná šířka chodníků a obrub na obou stranách.
- Prohledávatelný grafický výběr vanilla i modových bloků se skutečnými ikonami.
- Zaoblení zatáček, výškové profily, sklony, T/X křižovatky a kruhové objezdy.
- Plynulé změny šířky, přechody, odbočovací pruhy, ostrůvky a dělicí pásy.
- Zobrazení celého plánu, chybějících bloků nebo chybných bloků a překážek.
- Soupis materiálů: zbývající / celkový počet blokových pozic; dokončení v menu i HUD.
- Přejmenování, úprava, pozastavení, skrytí a potvrzené odstranění plánů.
- Automatické zachování uložených silnic z 0.3.0, včetně přesných stavů a natočení bloků.

**Road Design Tool zůstává ruční.** Studio nepokládá ani neodstraňuje bloky světa.
Automatickou stavbu nabízí výhradně nový Automatic Road Builder Tool s potvrzením
a kontrolou oprávnění. Příkazy `build`, `preview` a `undo` nejsou potřeba ani registrované.

## Instalace a začátek

1. Nainstaluj Minecraft **26.3**, **Fabric Loader 0.20.1+**, **Fabric API 0.170.0+26.3**
   a **Java 25+**. Na multiplayeru patří mod i Fabric API na server i klienty.
2. Do `mods` vlož `dejvax-road-builder-0.5.1-beta.jar` z
   [GitHub Releases](https://github.com/dejviiikk/dejvax-road-builder/releases/tag/v0.5.1-beta).
3. Vyrob **Road Design Tool** z jednoho železného ingotu a dvou tyček ve svislé řadě.
   Alternativně použij `/road tool`. Pravé tlačítko nástrojem otevře Studio.
4. Zvol **Nový plán → Trasa → Začátek**. Pravým tlačítkem označ dva povrchové bloky.
   Volba **Průjezdní bod** přidává další body před konec trasy.
5. V **Návrh** nastav šířky a materiály, napiš název a zvol **Uložit plán**.
6. Zavři menu a stav podle průhledných bloků. V **Materiál / postup** najdeš
   množství materiálů, filtry náhledu a krytí 5–90 %.

Podrobný postup a migrace: [Ruční stavba](docs/manual-construction.md).

## Uložené světy a omezení bety

Plány se ukládají do `dejvax-road-builder/projects.json` uvnitř světa. První
změna starého formátu vytvoří nezměněnou zálohu `projects.json.v1.bak`.
Starší šablony nemají uložené původní body trasy: lze je přejmenovat, pozastavit,
filtrovat a měnit materiály na přesných původních pozicích. Geometrii nových
plánů 0.4.0 lze znovu načíst a upravit. Nikdy se neodhaduje chybějící stará trasa.

- Nejvýše 16 plánů na hráče, 200 000 požadavků na plán, 500 000 na svět.
- Nová šablona vyžaduje načtené chunky. Náhled se vykresluje do 64 bloků.
- Materiály musí být položitelné suché bloky bez block entity; např. truhly se nenabízejí.
- Výběr v GUI používá výchozí stav bloku; explicitní natočení lze zadat přes `/road palette`.
- Rozpracované změny v editoru je nutné uložit. Uložené plány přetrvají vypnutí hry.
- Křižovatky používají sjednocený půdorys a ukončují značení před konfliktní plochou.
  Neřeší dopravní simulaci ani mimoúrovňové křižovatky.

## Vývoj a ověření

```powershell
powershell -NoProfile -File scripts/build.ps1
powershell -NoProfile -File scripts/build.ps1 -GradleTasks runClientGameTest
python scripts/package_release.py
```

Build spouští JUnit, skutečný Fabric GameTest server a kontrolu assetů/JARu.
Klientský test zvlášť ověřuje modely, GUI, výběr materiálu, trasu, ukládání,
pozastavení, odstranění a opětovné otevření světa. Druhý klientský scénář ověřuje
vlastní kreativní kategorii, všechny vanilla kategorie, globální hledání, nastavení
aktualizací a Minecraft OPEN_URL. Budoucí/nekompatibilní vydání a výpadek služby
testuje přes řízený lokální HTTP server; běžná automatická kontrola používá živé API.
Součástí je fixture projektů serializovaná publikovaným JARem 0.4.0, kterou test
načte ve skutečném světě 0.4.1. Testovací kód ani fixture nejsou v release JARu.
Třetí klientský scénář ověřuje automatický nástroj od skutečného síťového skenu přes
mapu a vykreslený náhled po postavenou síť, Undo/Redo, ochranu cizích změn, zrušení,
obnovu přerušeného záměru a odmítnutí automatických funkcí v Survival.
`dist` obsahuje distribuční mod a `SHA256SUMS.txt`; `-sources.jar` do hry nepatří.

Repozitář je **veřejný**: https://github.com/dejviiikk/dejvax-road-builder.
