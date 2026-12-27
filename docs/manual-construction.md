# Road Building Studio — ruční stavba 0.4.0

Road Builder ukládá plán požadovaných bloků a porovnává jej se světem. Stavíš
běžným pokládáním a těžením. Studio nepoužívá automatickou stavbu ani v Creative.

## Nástroj a body

Road Design Tool vyrob ze železného ingotu nad dvěma tyčkami. Zůstal mu původní
identifikátor `dejvax_road_builder:road_editor`, takže předměty ze starších světů
automaticky získají nové ovládání. Pravé tlačítko otevře hlavní menu, stejně jako
`/road`. `/road tool` přidá nástroj do inventáře.

V hlavním menu zvol **Nový plán**, potom **Trasa → Začátek**. Menu se zavře.
Drž nástroj a pravým tlačítkem vyber povrchový blok začátku a potom konce.
Souřadnice označeného bloku je výška povrchu vozovky; nástroj nepřidává blok nad něj.
Po výběru konce se menu znovu otevře. **Průjezdní bod** vkládá body v pořadí kliknutí
před konec. Můžeš kliknout vícekrát; Shift + pravé tlačítko nebo použití do vzduchu
ukončí označování a otevře Studio. Celkem může mít trasa 16 bodů.

## Návrh

V záložce **Návrh** pojmenuj silnici. **Šířky** nastavují vozovku 3–21 bloků,
1–4 pruhy (každý potřebuje nejméně dva bloky), chodník 0–6 a obrubu 0–3 bloky
na každé straně. Pruh ani obruba nejsou simulované dopravní objekty; jsou částí šablony.
Volba **Typ ulice / značení** nabízí vesnickou, jednosměrnou, městskou,
dvouproudou a obytnou předvolbu a bílé/žluté/žádné značení.

**Materiály** obsahují povrchy asphalt, curb, sidewalk, white/yellow marking,
shoulder, drain, crosswalk, stop, arrow, island, median a foundation. Kliknutí
otevře stránkovaný seznam ikon všech vhodných registrovaných Minecraft bloků.
Vyhledávání přijímá název nebo identifikátor, např. `minecraft:gray_concrete`.
Bloky s tekutinou nebo uloženými daty (např. truhly) se nenabízejí.

**Zatáčky / sklony / typ** nastavují poloměr, maximální sklon, procentní sklon,
koncovou šířku, dělicí pás, poloměr kruháče a hloubku podloží. Poslední stránka
přepíná přechody, odbočovací pruhy a ostrůvky. Typ cykluje ROAD, T, X, ROUNDABOUT.
Šablona křižovatky sjednocuje ramena, vnější obruby i chodníky a ukončuje
konfliktní podélné značení před středem.

**Uložit plán** zapíše požadavky i návrh. Všechny potřebné chunky musí být
načtené. Příliš dlouhou silnici rozděl na více plánů. Neuplatněné změny nejsou
automaticky uloženy: před odchodem ze světa stiskni Uložit plán.

## Stavba a náhled

Náhled používá skutečné modely a textury. Ukazuje povrch, obruby, chodníky,
značení, případné podloží i překážky v průjezdném prostoru. Dosah je 64 bloků
v načtených chunkech. Krytí je 5–90 %, nastavuje se po pěti procentech v menu.

- **Plán** zobrazuje celou šablonu; správně položené bloky jsou modře tónované.
- **Chybí** zobrazuje místa, kam je potřeba položit blok.
- **Chybné** zobrazuje oranžově nesprávný blok/stav a červeně překážky.
- Při vypnutém celém plánu lze zbývající dvě skupiny přepínat samostatně.

HUD ukazuje požadovaný a skutečný stav zaměřeného bloku, souřadnice, dokončení
a chyby. Počítá se přesný stav, tedy i natočení čáry nebo schodu. Původní terén
na místě plánovaného bloku je překážka k ručnímu odstranění. Náhled nezaručuje
dostupnost materiálů v inventáři a nepokládá bloky za hráče.

**Materiál / postup** uvádí zbývající / celkový počet blokových pozic pro vybraný
plán, včetně nenačtených míst. Nejde o počet craftů. Dokončení se znovu počítá
ze světa a HUD aktualizuje průběžně. Menu načte aktuální soupis při otevření
záložky. Požadavky na volný průjezd nejsou materiál, ale brání dokončení úseku.
Úseky jsou sloupce 16×16: dokončený je až sloupec se všemi správnými požadavky.

## Správa a starší plány

Hlavní menu uvádí všechny vlastní plány, včetně skrytých a pozastavených.
Kliknutím vybereš plán pro materiály a HUD. **Upravit** obnoví jeho uložené body,
rozměry a paletu. **Přejmenovat** změní jen název. **Pozastavit** vypne náhled
a průběžný serverový sken; **Pokračovat** jej obnoví. **Skrýt náhled** pouze
skryje prostorové modely. Odstranění vyžaduje druhé potvrzující kliknutí a smaže
jen plán; skutečné bloky ve světě zůstávají.

Silnice uložené v 0.3.0 se načtou se stejnými UUID, vlastníky, přesnými bloky,
orientací, původním terénem, názvy, výběrem, viditelností a krytím. První zápis
formátu 2 uchová původní soubor jako `projects.json.v1.bak`. Poškozený nebo
neznámý formát se nepřepisuje a zůstává k ruční obnově.

Staré plány nemají body trasy. Jejich geometrie se proto nemění. Pro úpravu
materiálu vyber starší plán, v **Materiál / postup** klikni na původní materiál,
vyber náhradu a v **Návrh** stiskni **Uložit plán**. Náhrada zachová všechny
pozice i požadavky na průjezd; změní se jen vybraný materiál na výchozí stav
nového bloku. Pro jinou trasu vytvoř nový samostatný plán.

## Příkazy pro pokročilé

Grafické ovládání nevyžaduje příkazy. Pro původní postup zůstávají `/road point x y z`,
`clear`, `back`, `stage`, `unstage`, `attach x y z`, `detach`, `width`, `lanes`,
`sidewalk`, `curbs`, `preset village|one_way|city|two_lane|residential`, `material`,
`marking`, `mode`, `curve`, `max_grade`, `slope`, `end_width`, `median`, `radius`,
`foundation`, `crossings on|off`, `turn_lanes on|off`, `islands on|off`,
`/road project create název`, `list`, `select název`, `status`, `materials`,
`opacity 5..90`, `show`, `hide`, `delete confirm název` a `/road palette role block[state=value]`.
Příkazová paleta umožňuje explicitní natočení a další vlastnosti bloku.
Staré příkazy pro automatické pokládání, preview a undo už nejsou registrované.
