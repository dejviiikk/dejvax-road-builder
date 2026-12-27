# Road Builder — 0.3.0 BETA

**Manual Construction Mode · Minecraft Java 26.3 · Fabric**

Silniční editor s trvalými prostorovými šablonami pro ruční stavbu. Vyber body,
nastav geometrii a materiály, ulož projekt a stav podle průhledných modelů bloků.
Ruční režim i příprava trasy fungují v **Survival bez OP**. Automatická stavba
zůstává volitelná a vyžaduje **Creative + OP úrovně 2**.

## Novinky 0.3.0 BETA

- Trvalý klientský náhled každého chybějícího bloku v načtené oblasti do 64 bloků;
  skutečné textury a modely asfaltu, obrub, chodníků a značení, bez časového limitu.
- Vlastní paleta vanilla bloků i bloků Road Builderu, včetně explicitních stavů.
- HUD s názvem projektu, dokončením a informací o zaměřeném bloku šablony nebo světa.
- Materiálový seznam s celkovým a zbývajícím počtem blokových pozic.
- Oranžové zvýraznění nesprávného bloku/stavu a červené zvýraznění překážek.
- Automatický přepočet dokončených požadavků a dokončených úseků 16×16 sloupců.
- Nastavitelné krytí náhledu 5–90 % pro každý projekt.
- Ukládání šablon, vybraného projektu, krytí a viditelnosti do světa.
- Až 16 vlastních projektů na hráče, více současně viditelných šablon a obnovení
  po odpojení i vypnutí hry. Šablony se automaticky synchronizují se serverem.

Podrobný postup, všechny příkazy a význam barev: **[Ruční stavba](docs/manual-construction.md)**.

## Novinky 0.2.0

- Plynulé zaoblení lomů pomocí vzorkované Bézierovy křivky.
- Výškový profil podle bodů nebo zadaného procentního sklonu; kontrola maxima.
- T a X křižovatky s automatickými nebo vlastními rameny.
- Kruhové objezdy se souvislou vozovkou a zvýšeným středovým ostrůvkem.
- Automatické přechody, stopčáry na příjezdové polovině a odbočovací pruhy
  s rozšířením příjezdu a šipkou pro jízdu rovně/odbočení vlevo.
- Volitelné zvýšené dopravní ostrůvky a dělicí pásy.
- Plynulé rozšíření nebo zúžení vozovky mezi počáteční a koncovou šířkou.
- Sjednocení až osmi tras v jedné stavební operaci a napojení na existující
  rovné komunikace z bloků tohoto modu, včetně cest z 0.1.0.
- Ohraničené doplnění podloží a volitelné odstranění přírodní zeminy nad vozovkou.

**Křižovatka se počítá jako společná plocha všech ramen.** Obruby a chodníky
vznikají až podél vnější hranice sloučené vozovky. Dělicí čáry, pásy a ostrůvky
se ukončují před konfliktní plochou; přes střed není přetažené značení druhé
silnice. Náhled i stavba používají stejný výpočet. Provoz se předpokládá vpravo.

## Instalace

1. Nainstaluj Minecraft Java **26.3** a **Fabric Loader 0.20.1 nebo novější**.
2. Do složky `mods` vlož **Fabric API 0.170.0+26.3** a
   `dejvax-road-builder-0.3.0-beta.jar` z tohoto projektu.
3. Použij **Java 25 nebo novější**. Na multiplayeru musí být mod i Fabric API
   na serveru a všech připojených klientech.
4. Pro ruční projekty stačí běžný Survival hráč. Pro volitelnou automatickou
   stavbu otevři Creative svět s povolenými příkazy nebo použij OP úrovně 2.

JAR je v `build/libs` po úspěšném sestavení. Soubor s koncovkou `-sources.jar`
obsahuje zdrojové kódy a do hry nepatří.

## Rychlý začátek — ruční stavba

1. Napiš `/road`, získej nástroj přes `/road tool` a vyber povrchové bloky začátku,
   konce a dalších směrových/výškových bodů.
2. Nastav šířku, chodníky, pruhy a ostatní geometrii. Pro vanilla asfalt například
   použij `/road palette asphalt minecraft:gray_concrete`.
3. Použij `/road project create Moje silnice`. Uloží se úplná šablona, svět se nezmění.
4. Začni ručně vykopávat překážky a pokládat bloky podle průhledného náhledu.
   Položené správné bloky z náhledu zmizí a započítají se do dokončení.
5. `/road project materials` ukáže všechny materiály. `/road project status`
   zobrazí aktuální souhrn, `/road project opacity 60` změní krytí.
6. `/road project list` vypíše projekty a `/road project select Moje silnice`
   vybere projekt pro příkazy. Více viditelných projektů se zobrazuje současně.

Uložená šablona se při změnách geometrie nebo palety automaticky nepřepisuje.
Pro jinou šablonu vytvoř nový projekt. `/road clear` maže jen rozpracovanou
geometrii; uložené projekty ani postavené bloky tím nemažeš.

## Volitelná automatická stavba

1. Napiš `/road`. V chatu se otevře klikací editor.
2. Klikni na **Nástroj** nebo použij `/road tool`.
3. S nástrojem v ruce klikni pravým tlačítkem na **povrchový blok** začátku a
   potom konce silnice. Povrch vozovky nahradí právě tuto vrstvu bloků.
4. Pro další lomy nebo výšky přidej další body. **Shift + pravé kliknutí**
   na blok otevře editor bez přidání bodu.
5. Vyber předvolbu a uprav šířku, pruhy, chodníky, asfalt a barvu značení.
6. Klikni na **NÁHLED**. Barevné částice zobrazí vzorky budoucího povrchu po dobu
   30 sekund, do vzdálenosti 96 bloků od hráče. Svět se tím nemění.
7. Klikni na **POSTAVIT**. Mod provede nejvýše 512 změn za tick.
8. **Vrátit stavbu** obnoví poslední provedené změny z aktuální herní relace.
   Bloky, které mezitím někdo změnil, přeskočí.

Po změně nastavení nebo bodů je nutné náhled zopakovat. Pokud se mezi náhledem
a potvrzením změní pozorovaný blok, mod vyžádá nový náhled. V jeden okamžik probíhá na serveru jedna
stavební nebo vratná operace.

## Obsah

- 3 odstíny asfaltu: tmavý, běžný a světlý.
- Bílé a žluté směrové značení pro každý odstín asfaltu — dalších 6 bloků.
- Obrubník, chodníkové dlaždice, krajnice a silniční vpusť.
- Nově 3 přechody, 3 stopčáry a 3 směrové šipky pro jednotlivé asfalty,
  dopravní ostrůvek a dělicí pás: **24 stavebních bloků a nástroj Silniční editor**.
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
| `/road clear` | Vymaže všechny body, uložené trasy a napojení; zachová nastavení a vrácení stavby |
| `/road new` | Vymaže jen rozpracované body; zachová uložené trasy a napojení |
| `/road stage` | Uloží rozpracovanou trasu s jejím nastavením do společné sítě a vyprázdní body |
| `/road unstage` | Odebere poslední uloženou trasu |
| `/road attach <x> <y> <z>` | Připojí existující rovnou cestu v okolí vybraného povrchového bloku |
| `/road detach` | Vymaže všechna napojení na existující cesty |
| `/road preset <typ>` | Použije jednu z pěti předvoleb |
| `/road width <3–21>` | Šířka vozovky v blocích |
| `/road lanes <1–4>` | Počet pruhů; každý potřebuje nejméně 2 bloky |
| `/road sidewalk <0–6>` | Šířka chodníku na každé straně |
| `/road material <dark/standard/light>` | Odstín asfaltu |
| `/road marking <white/yellow/none>` | Barva dělicích čar |
| `/road preview` | Náhled a předběžná kontrola trasy |
| `/road build` | Potvrzení aktuálního náhledu |
| `/road undo` | Vrácení poslední stavby v této relaci |

| Pokročilé nastavení | Význam |
| --- | --- |
| `/road mode <road/t/x/roundabout>` | Režim trasy, T, X nebo kruháče |
| `/road curve <0–32>` | Délka zaoblení u kontrolního bodu; 0 = ostrý lom, výchozí 8 |
| `/road max_grade <1–50>` | Maximální podélný sklon v procentech; výchozí 25 |
| `/road slope <-50–50>` | Vynucený sklon od prvního bodu, v mezích maxima; 0 = výšky podle bodů |
| `/road end_width <0/3–21>` | Koncová šířka vozovky; 0 = počáteční šířka |
| `/road crossings <on/off>` | Automatické přechody na ramenech; výchozí on |
| `/road turn_lanes <on/off>` | Rozšířené příjezdy s přidaným pruhem a šipkou; výchozí off |
| `/road islands <on/off>` | Zvýšené ostrůvky na příjezdech; výchozí off |
| `/road median <0–3>` | Šířka zvýšeného dělicího pásu uvnitř vozovky; výchozí 0 |
| `/road radius <8–40>` | Poloměr osy kruhového objezdu; výchozí 14 |
| `/road earthworks <on/off>` | Odstranění přírodních bloků do průjezdné výšky; výchozí off |
| `/road foundation <0–16>` | Maximální hloubka doplnění podloží; výchozí 8, 0 vypne doplňování |

Pokročilé volby jsou také klikací v `/road`. Číselná volba připraví příkaz do
chatu pro dopsání hodnoty. Předvolby typu `city` mění základní materiál a rozměry,
pokročilé nastavení zachovávají. U dělicího pásu musí po odečtení jeho šířky
zůstat nejméně dva bloky na každý pruh.

## Příklady

### Zaoblená trasa a kopec

V režimu `road` vyber začátek, směrové body a konec. Zaoblení zkracuje lom
uvnitř jeho rohu: křivka nemusí procházet přesně prostředním bodem. Velikost
zaoblení se omezí na 40 % sousedních úseků, aby se sousední zatáčky nepřekrývaly.

```text
/road clear
/road mode road
/road curve 16
/road point 0 64 0
/road point 40 68 0
/road point 40 72 40
/road end_width 13
/road preview
/road build
```

Při `/road slope 10` se výška od prvního bodu zvedá o 10 bloků na 100 bloků
vodorovné délky; výšky dalších bodů se pak nepoužijí. Záporná hodnota znamená
klesání. `/road slope 0` znovu zapne interpolaci výšek vybraných bodů.
Výšky povrchu se zaokrouhlují na celé bloky; nejde o vlastní šikmé bloky.

### T, X a kruhový objezd

Nejprve vyber **střed**, potom **směr a délku prvního ramene**. Ze dvou bodů
se automaticky vytvoří kolmá ramena stejné délky. T má ramena ve směru druhého
bodu, proti němu a po otočení do směru +90° v souřadnicích X/Z. X a kruháč mají
čtyři ramena. Alternativně zadej střed a všechny 3 konce T, 4 konce X nebo
3–4 konce kruháče; vlastní ramena musí svírat nejméně 45°.

```text
/road clear
/road mode x
/road slope 0
/road end_width 0
/road point 0 64 0
/road point 40 64 0
/road crossings on
/road turn_lanes on
/road islands on
/road preview
/road build
```

Pro kruháč použij `/road mode roundabout` a `/road radius 14`. Rameno musí být
dost dlouhé pro prstenec, přechod a příjezd. Editor sdělí požadovanou minimální
délku. Všechna ramena explicitní křižovatky jsou v jedné výšce. Svažující se
příjezdy vyřeš navazující samostatnou trasou.

### Sjednocená síť a napojení na starší cestu

Pro více tras vyber první, nastav její parametry a použij `/road stage`.
Pak vyber a nastav další trasu. Náhled zobrazuje celou síť; křížení a napojení
ve stejné výšce se přepočítají společně. Lze použít i pouze uložené trasy bez
rozpracovaných bodů. `/road unstage` odebere poslední uloženou trasu.

U již postavené cesty použij `/road attach x y z` na její rovný asfaltový úsek.
Editor změří šířku, chodníky, odstín, počet pruhů ze značení a fázi přerušované
čáry; vypíše souřadnice středu. Tento střed přidej do nové trasy a vyber její
druhý konec. Nová stavba přepočítá i okolí napojení na starší silnici a odstraní
tam původní příčnou obrubu i pokračování středové čáry. Za přepočítaným úsekem
zůstává starší cesta otevřená, se stejnou šířkou a rytmem značení.

Import v BETA rozpoznává rovné, vodorovné úseky **z bloků Dejvax Road Builder**
bez sousední křižovatky, přechodu, dělicího pásu nebo měnící se šířky. Vyžaduje
zhruba 20–31 bloků rovné cesty na každou stranu vybraného bodu (podle šířky
a odbočovacích pruhů). Nejednoznačné nebo nesouměrné napojení odmítne.
Bez dělicích čar se předpokládá jeden pruh. Automatické rozpoznání libovolné
vanilkové pěšiny nebo cizího silničního modu není součástí tohoto vydání.

## Rozsah geometrie a volitelné automatické stavby

- **2–16 bodů** na trasu, až **8 tras** v jedné operaci, nejvýše **512 bloků**
  na samostatnou trasu, **256 bloků** na rameno explicitní křižovatky a
  **1536 bloků** celkové délky sítě. Limit **40 000 povrchových sloupců**
  a **200 000 změn** včetně podloží a úprav průjezdné výšky.
- Trasy musí být ve stejné dimenzi. Křížení v různých výškách mod odmítne;
  mosty a mimoúrovňové křižovatky nejsou podporovány. Automatická křížení
  vyžadují úhel alespoň 30°; pro souběžné spojování použij jednu trasu se změnou
  šířky. Diagonální i zaoblené
  silnice mají blokový okraj; textury značení se orientují podle převládající
  osy. Změna šířky a výšky je kvantovaná na Minecraft bloky.
- Mod nahrazuje povrchovou vrstvu v celé šířce. **Běžné bloky v této vrstvě
  mohou být nahrazeny**, proto náhled kontroluj a pracuj s kopií důležité mapy.
- Nad povrchem kontroluje 3 bloky průjezdné výšky, nad zvýšenými ostrůvky ještě
  o blok výše. Bez zemních prací odstraní jen nahraditelné rostliny. Zapnuté
  zemní práce dovolí odstranit kámen, zeminu, písek, štěrk a další explicitně
  povolené přírodní bloky, nikoli libovolné stavby. Nejde o rozsáhlý výkop kopce:
  vyšší překážka zůstane důvodem pro odmítnutí trasy.
- Podloží doplňuje kamenem pouze do prázdného nebo nahraditelného prostoru,
  až k pevnému podkladu v nastaveném limitu. Kapaliny nebo nepodepřenou vyšší
  vozovku odmítne. Zemní práce a hloubka podloží se používají pro celou aktuální
  operaci podle nastavení zobrazeného při náhledu; geometrie uložených tras
  si zachovává vlastní materiály, rozměry a ostatní pokročilé parametry.
- Nezasahuje do nenačtených chunků, za hranice světa, do kapalin, nezničitelných
  bloků a bloků s daty (například truhly). Respektuje vestavěnou ochranu spawnu
  a `mayInteract`. Integrace automatické stavby s claim/protection mody není součástí BETA.
- Během dávkované stavby přeskočí mezitím upravené nebo nepřístupné bloky.
  Přerušená stavba může zůstat částečná; dokončené změny lze vrátit, dokud je
  hráč připojený. Ztráta Creative nebo změna dimenze operaci zastaví.
- Rozpracovaný výběr, nastavení geometrie i historie automatického vrácení jsou pouze v paměti. Odpojení hráče nebo
  restart serveru je smaže; další automatická stavba nahradí předchozí historii vrácení.
  **Uložené ruční projekty jsou naopak trvalé**, včetně palety, krytí a viditelnosti.
- Krátký automatický náhled je omezený na nejvýše 400 částic na obnovu. Zobrazí rozložení povrchu,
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

`build` spustí **63 jednotkových testů** geometrie, projektů a ukládání i **4 vlastní
serverové Fabric GameTests a interní kontrolní test Fabricu** v odděleném
testovacím světě. Konfigurace testovacího serveru přijímá Minecraft EULA
(`eula = true`). Testovací mod se nepřibaluje do distribučního JARu.

```powershell
python scripts/generate_assets.py
python scripts/verify_assets.py
```

První skript reprodukovatelně vytváří originální pixelové textury a JSON
definice; druhý ověří jejich vazby a obsah distribučního JARu. Testy ověřují také
skutečnou stavbu a vrácení křižovatky, svahu s podložím a zemními pracemi,
napojení na existující cestu i kruháče. Geometrické testy exportují půdorysy do
`build/geometry`. Volitelný vývojový skript `python scripts/render_geometry.py`
z nich pomocí Pillow vytvoří kontrolní obrázek; není součástí runtime závislostí
modu ani screenshotem grafického klienta.

Klientský test spustíš samostatně přes `gradlew runClientGameTest`. Ověřuje
prostorové modely, diagnostiku, dvě úrovně krytí, více současných projektů
a jejich obnovení po zavření a opětovném otevření světa. Snímky jsou ve
`build/run/clientGameTest/screenshots`. Testovací mixin umístí viditelné okno
na zjištěný vedlejší monitor bez aktivace; do distribučního JARu se nepřibaluje.
Žádné herní
soubory, světy ani závislosti se neukládají do Gitu. Projekt nemá GitHub Actions.

## Distribuce

Soukromý repozitář: https://github.com/dejviiikk/dejvax-road-builder

Podklady pro budoucí stránku na CurseForge jsou v `docs/curseforge-description.md`.
Projekt na CurseForge se tímto automaticky nezakládá ani nepublikuje.

Copyright © 2026 Dejvax. Všechna práva vyhrazena.
