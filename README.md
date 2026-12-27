# Dejvax Road Builder — 0.4.0 BETA

**Road Building Studio · Minecraft Java 26.3 · Fabric · Java 25**

Navrhni silnici přes grafické menu a postav ji ručně podle prostorové šablony.
Road Design Tool označuje body ve světě, Studio nastavuje rozměry a materiály
a náhled ukazuje přesné pozice potřebných bloků. Mod funguje v Survival bez OP.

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

**Silnice se nestaví automaticky.** Nástroj nikdy nepokládá, neodstraňuje ani
nenahrazuje bloky světa. Staré automatické příkazy `build`, `preview` a `undo`
byly odstraněny. Náhled je pouze klientská pomůcka pro běžné ruční stavění.

## Instalace a začátek

1. Nainstaluj Minecraft **26.3**, **Fabric Loader 0.20.1+**, **Fabric API 0.170.0+26.3**
   a **Java 25+**. Na multiplayeru patří mod i Fabric API na server i klienty.
2. Do `mods` vlož `dejvax-road-builder-0.4.0-beta.jar` z
   [GitHub Releases](https://github.com/dejviiikk/dejvax-road-builder/releases/tag/v0.4.0-beta).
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
pozastavení, odstranění a opětovné otevření světa. Testovací kód není v release JARu.
`dist` obsahuje distribuční mod a `SHA256SUMS.txt`; `-sources.jar` do hry nepatří.

Repozitář je **veřejný**: https://github.com/dejviiikk/dejvax-road-builder.
