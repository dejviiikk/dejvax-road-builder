# Ruční stavba — 0.3.0 BETA

Ruční režim vytváří uloženou šablonu, nikoli hotovou silnici. Bloky získáváš
a pokládáš běžným způsobem; mod je za tebe neumísťuje ani nespotřebovává materiál.
Funguje v Survival i Creative a nepotřebuje OP. Platí běžná pravidla světa
a ochranných modů pro tvé vlastní pokládání a bourání.

## Od trasy k projektu

```text
/road clear
/road mode road
/road preset city
/road tool
```

Pravým kliknutím nástroje označ povrchové bloky začátku a konce; další body
určují zatáčky a výškový profil. Případně použij `/road point x y z`. V `/road`
je nadále k dispozici geometrie 0.2.0: zatáčky, svahy, koncová šířka, T/X,
kruháče, odbočovací pruhy, ostrůvky a společná síť přes `/road stage`.

```text
/road project create Městská ulice
```

Při vytvoření projektu musí být jeho oblast načtená. Uloží se každý potřebný
povrchový blok, případný zvýšený prvek, doplňované podloží a požadovaná volná
průjezdná výška. Počítají se i místa, kde už je správný blok. Bloky světa se
nezmění. Název má 1–48 písmen, číslic, mezer, _ nebo -.

Uložený projekt je samostatný snapshot. Změny rozpracovaných bodů, nastavení
nebo palety ovlivní až další vytvořený projekt. `/road clear`, `/road new`
a odpojení hráče nemažou už uložené projekty.

## Náhled a kontrola

- Chybějící blok: jeho skutečný model a textura s nastaveným krytím.
- **Oranžová**: nesprávný položený blok nebo jiné vlastnosti, například natočení.
- **Červená**: překážka k odstranění, například původní zemina, kapalina nebo
  blok zabírající požadovanou průjezdnou výšku.
- Správný blok: náhled v dané pozici zmizí a požadavek je dokončený.
- Nenačtená pozice: nepočítá se jako dokončená, dokud ji svět nenačte.

Původní stav při vytvoření šablony se ukládá. Jiný následně položený blok
se označí jako nesprávný; původní nevyhovující blok jako překážka. Jiné známé
silniční/paletové materiály se také označí jako nesprávné. Prázdné nebo
nahraditelné místo se označí jako chybějící. Porovnává se **celý block state**,
nejen identifikátor bloku. U schodů, desek a značení proto záleží na vlastnostech.

Každý chybějící blok do 64 bloků od kamery v načtené a viditelné oblasti má
prostorový náhled. Nejde o vzorkování částic ani o náhled s expirací. Běžné
zakrývání geometrií světa platí také pro šablonu; podzemní podloží uvidíš po
odkrytí. Vyšší krytí nemění kolize ani možnost interakce se skutečnými bloky.

HUD ukazuje aktivní projekt a počet správně dokončených stavebních bloků, chybějících,
nesprávných, překážejících a nenačtených míst. Prázdná průjezdná výška nenavyšuje
počet hotových stavebních bloků; její překážky a nenačtená místa se však do
diagnostiky započítávají. Úsek 16×16 sloupců je dokončený
jen tehdy, když je splněn každý jeho požadavek včetně průjezdné výšky a podloží.
Souhrn server průběžně přepočítává v dávkách; u velkých šablon může mít několik
sekund zpoždění. `/road project status` vyvolá okamžitý přepočet.

Při pohledu na šablonu do vzdálenosti 8 bloků HUD ukazuje projekt, souřadnice,
požadovaný stav, skutečný stav a výsledek kontroly. Mimo šablonu ukazuje běžný
zaměřený skutečný blok. Dokončení se nikdy neukládá jako pevná fajfka:
po rozbití hotového bloku se požadavek automaticky vrátí mezi nedokončené.

## Vanilla bloky a paleta

```text
/road palette asphalt minecraft:gray_concrete
/road palette curb minecraft:smooth_stone
/road palette sidewalk minecraft:stone_bricks
/road palette white minecraft:white_concrete
/road palette foundation minecraft:cobblestone
/road project create Vanilla silnice
```

Paleta přijímá vanilla i Road Builder bloky a explicitní vlastnosti:
`minecraft:stone_slab[type=top]`. Přijímá položitelný suchý blok bez block entity;
truhly, značky s daty, kapaliny nebo vzduch paletou nepřiřadíš. Materiálové role:

| Role | Použití |
| --- | --- |
| `asphalt` | Vozovka |
| `white`, `yellow` | Dělicí značení |
| `curb`, `sidewalk`, `shoulder`, `drain` | Obruby, chodníky, krajnice, vpusti |
| `crosswalk`, `stop`, `arrow` | Přechody, stopčáry, šipky |
| `island`, `median` | Zvýšené ostrůvky a dělicí pás |
| `foundation` | Doplňované podloží |

Vlastní materiál používá přesně zadané vlastnosti; mod za něj nedovozuje směrové
vlastnosti jiné rodiny bloků. Výchozí značení Road Builderu si orientaci podle
trasy zachovává. Paleta se vztahuje na další vytvářený projekt, nikoli na již
uložené šablony nebo starý automatický režim. `/road palette reset` obnoví
výchozí materiály. Rozpracovaná paleta se po odpojení vymaže; uložené bloky
v projektech zůstanou.

## Materiály

`/road project materials` vypíše všechny materiály vybraného projektu jako
**celkem / zbývá**. Celkový počet zahrnuje správně hotové pozice, zbývající
jejich počet odečte. Nenačtené pozice zůstávají mezi zbývajícími. Volná výška
není materiál a do soupisu se nezahrnuje. Vlastnosti stejného bloku se pro tento
soupis sčítají pod jedním identifikátorem.

Počty představují blokové pozice, nikoli craftovací suroviny nebo přesný počet
kusů v inventáři. Například dvojitá deska je jedna pozice, přesto pro její ruční
položení potřebuješ dvě desky. Mod nenabízí automatické doplňování inventáře.

## Více projektů a ukládání

| Příkaz | Výsledek |
| --- | --- |
| `/road project create Název` | Uloží aktuální geometrii a paletu, vybere nový projekt |
| `/road project list` | Vypíše vlastní projekty a jejich viditelnost |
| `/road project select Název` | Vybere projekt pro HUD a další projektové příkazy |
| `/road project show` / `hide` | Zapne/vypne náhled vybraného projektu |
| `/road project opacity 5–90` | Změní krytí modelů vybraného projektu |
| `/road project materials` | Vypíše úplný materiálový soupis |
| `/road project status` | Přepočítá dokončení |
| `/road project delete confirm Název` | Odstraní jen šablonu, postavené bloky zachová |

Projekty patří svému tvůrci. Jiní hráči je nemohou vybírat ani mazat.
Současně mohou být viditelné všechny vlastní zapnuté projekty v aktuální dimenzi;
HUD se souhrnem patří vybranému projektu. Překrývající se projekty s různými
materiály mohou vyžadovat vzájemně neslučitelné bloky: nepotřebnou šablonu skryj.

Šablony se okamžitě ukládají do souboru světa
`dejvax-road-builder/projects.json`. Ukládá se také výběr, viditelnost a krytí.
Soubor patří do zálohy světa a nepublikuje se do Gitu ani k vydání modu.
Přepis používá dočasný soubor a atomické nahrazení, kde je podporované.
Při poškozeném souboru, neznámé verzi nebo chybějícím bloku se správa projektů
vypne s chybou a původní soubor se zachová.

Limity BETA: 16 projektů na hráče, 128 projektů na svět, 200 000 požadavků
na projekt, 500 000 požadavků celkem a 96 MB uloženého souboru. Příprava
geometrie si zachovává limity 0.2.0. Počet požadavků zahrnuje také volnou výšku.

## Automatická stavba

Stále existují `/road preview`, `/road build` a `/road undo`, vyžadující Creative
a OP úrovně 2. Pracují s rozpracovanou geometrií, nikoli s vybraným ručním
projektem. Jejich krátký částicový náhled je oddělený od uložených šablon.
V ručním režimu běžné pokládání i bourání provádí hráč a vrací je sám;
automatické Undo tyto ruční změny nezaznamenává.
