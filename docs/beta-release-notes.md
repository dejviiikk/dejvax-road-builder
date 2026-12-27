# Dejvax Road Builder 0.4.0 BETA — Road Building Studio

Kompletní přepracování ovládání pro ruční stavbu silnic. Road Design Tool
otevírá grafické Studio se všemi vlastními rozpracovanými plány.

- Výběr začátku, konce a průjezdních bodů přímo ve světě.
- GUI rozměrů vozovky, pruhů, chodníků a obrubníků.
- Prohledávatelný výběr ikon vanilla i modových stavebních bloků.
- Úprava zatáček, sklonů, křižovatek a kruhových objezdů.
- Filtry plánovaných/chybějících/chybných bloků a krytí 5–90 %.
- Materiálový seznam, zbývající množství, postup výstavby a HUD.
- Přejmenování, úprava, pozastavení, skrytí a potvrzené odstranění plánů.
- Uložené silnice 0.3.0 zůstávají zachovány; první změna vytvoří zálohu formátu 1.
- Nové plány ukládají trasu i nastavení. Starší šablony umožňují přesné náhrady
  materiálů bez odhadování chybějících bodů trasy.
- Automatické pokládání, odstraňování, preview a undo byly odstraněny.

**Silnice stavíš ručně. Studio pouze ukazuje, kam patří který blok.**

Instalace: Minecraft **26.3**, Java **25+**, Fabric Loader **0.20.1+** a
Fabric API **0.170.0+26.3**. Distribuční JAR vlož do `mods` na klientu i serveru.
Road Design Tool vyrob z železného ingotu a dvou tyček nebo použij `/road tool`.

Přílohy: `dejvax-road-builder-0.4.0-beta.jar` a `SHA256SUMS.txt`.
Podrobný návod je v `docs/manual-construction.md` veřejného repozitáře.

Ověřeno: 66 JUnit testů, všechny 4 serverové GameTesty, skutečný klientský
průchod Studiem včetně úpravy materiálu staršího plánu a opětovného otevření
světa, 24 kompletních blokových assetů, 127 JSON souborů a distribuční JAR.
