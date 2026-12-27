# Road Builder — 0.3.0 BETA

**Manual Construction Mode**

Vyber body, nastav silnici a ulož stavební projekt. Trvalý prostorový náhled
ukáže potřebné bloky a ty je ručně postavíš. Funguje i v Survival bez OP.

## Ruční výstavba

- Skutečné průhledné modely asfaltu, obrub, chodníků a značení bez expirace.
- Vanilla i Road Builder paleta materiálů a úplný materiálový soupis.
- Informace o zaměřeném bloku, požadovaném stavu a aktuálním dokončení.
- Oranžové chyby a červené překážky; správně položený blok z náhledu zmizí.
- Počítání dokončených požadavků a dokončených úseků, krytí 5–90 %.
- Více současných projektů, ukládání po vypnutí hry a obnovení při připojení.

Začni `/road project create Moje silnice` po výběru bodů v editoru `/road`.
Náhled zobrazuje každý potřebný blok v načtené oblasti do 64 bloků od kamery.

## Pokročilé komunikace a křižovatky

- Plynulé zatáčky s nastavitelnou délkou zaoblení.
- Silnice do kopce, volitelný procentní sklon a kontrola maximálního sklonu.
- Křižovatky T a X, kruhové objezdy, automatické přechody a stopčáry.
- Odbočovací pruhy se šipkami, zvýšené ostrůvky a dělicí pásy.
- Postupné rozšiřování a zužování vozovky.
- Sjednocená geometrie až osmi tras v jedné operaci.
- Napojení na rozpoznané rovné cesty z bloků tohoto modu, včetně předchozí verze.
- Automatická návaznost čar, chodníků a obrubníků v přepočítaném napojení.

Křižovatka vytváří společnou vozovku všech ramen. Chodníky a obruby se odvozují
z její vnější hranice a značení se ukončuje před konfliktní plochou.

## Nové stavební bloky

- Tři odstíny asfaltu.
- Bílé a žluté vodorovné značení v každém odstínu asfaltu.
- Obrubníky a chodníkové dlaždice.
- Krajnice a silniční vpusti.
- Přechody, stopčáry a směrové šipky ve všech třech odstínech asfaltu.
- Dopravní ostrůvek a dělicí pás — celkem 24 stavebních bloků.

## Silniční editor

- Výběrový nástroj pro označení začátku, konce a lomových bodů.
- Klikací nastavení v chatu příkazem `/road`.
- Nastavitelná šířka vozovky, počet jízdních pruhů a šířka chodníků.
- Výběr odstínu asfaltu a barvy značení.
- Barevný částicový náhled před postavením a potvrzení stavby.
- Vrácení poslední stavby v aktuální herní relaci.

## Typy komunikací

- Úzká vesnická silnice.
- Městská jednosměrka.
- Běžná městská komunikace.
- Dvouproudá silnice.
- Obytná ulice.

Geometrie nadále podporuje rovné, zaoblené a svažující se trasy. Explicitní
křižovatky a kruháče jsou v jedné výšce; provoz se předpokládá vpravo.
Ruční šablona svět nemění; materiály získáváš a bloky pokládáš sám.
Volitelná automatická stavba vyžaduje Creative a OP úrovně 2; nahrazuje
povrchovou vrstvu, doplňuje podloží a nabízí omezené zemní práce.
Výšky a zatáčky jsou kvantované na běžné Minecraft bloky.
Nejsou podporovány mosty, mimoúrovňová křížení ani integrace s claim mody. Před stavbou zkontroluj
náhled; u důležitých světů si zachovej zálohu.

**Požadavky:** Minecraft Java 26.3, Java 25+, Fabric Loader 0.20.1+ a
Fabric API 0.170.0+26.3. Mod i API nainstaluj na klienta a server.

Tento soubor je připravený popis, nikoli potvrzení publikace na CurseForge.
