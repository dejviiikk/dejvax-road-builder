Road Builder **0.3.0 BETA — Manual Construction Mode**.

Minecraft Java **26.3** · Fabric Loader **0.20.1+** · Fabric API **0.170.0+26.3** · Java **25+**.

- Ruční stavba podle uloženého projektu v Survival i Creative bez požadavku na OP.
- Prostorový náhled skutečných modelů asfaltu, obrub, chodníků a značení.
  V načtené oblasti do 64 bloků se zobrazuje každý potřebný chybějící blok bez expirace.
- Vanilla i Road Builder materiály přes `/road palette`; přesné porovnání vlastností bloků.
- HUD se zaměřeným blokem, požadovaným/skutečným stavem a souhrnem dokončení.
- Soupis všech materiálů, zbývající blokové pozice, zvýraznění chyb a překážek.
- Krytí náhledu 5–90 %, více současných projektů a uložení do světa včetně nastavení.
- Dokončení se přepočítává ze světa; rozbitý hotový blok se vrátí mezi chybějící.
- Automatická stavba 0.2.0 zůstává volitelná a vyžaduje Creative + OP úrovně 2.

Začni `/road`, vyber body a nastav geometrii. `/road project create Moje silnice`
uloží šablonu a zobrazí trvalý náhled. `/road project materials` ukáže soupis,
`/road project list` spravuje výběr a `/road project opacity 60` změní krytí.

Šablona neumisťuje bloky za hráče. Vlastní bloky pokládáš i bouráš běžným způsobem.
Paleta se vztahuje na další vytvářený projekt. Uloženou šablonu změna rozpracované
trasy nepřepisuje. Všechny původní bloky a geometrické režimy jsou zachované.

Limity: 16 projektů na hráče, 128 projektů na svět, 200 000 požadavků na projekt,
500 000 požadavků celkem. Krytí náhledu a viditelnost se ukládají do souboru světa
`dejvax-road-builder/projects.json`; zahrň jej do zálohy světa.

`SHA256SUMS.txt` ověřuje instalační JAR. Podrobný český návod je v README a
`docs/manual-construction.md`. Vydání je v soukromém GitHub repozitáři;
na CurseForge ani jiné katalogy se tímto automaticky nepublikuje.

Ověření: 63 jednotkových testů, čtyři vlastní serverové GameTests a interní
test Fabricu. Klientský GameTest ověřuje skutečné vykreslení, krytí 40/75 %,
informace o zaměřené šabloně, dvě současné šablony a obnovení po opětovném
otevření světa. Distribuční kontrola ověřuje klientský entrypoint i vyloučení
testovacího modu a testovacích mixinů.
