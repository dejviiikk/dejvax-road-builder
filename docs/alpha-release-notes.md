Dejvax Road Builder **0.2.0 ALPHA** — Advanced Roads and Intersections.

Minecraft Java **26.3** · Fabric Loader **0.20.1+** · Fabric API **0.170.0+26.3** · Java **25+**.

- Zaoblené zatáčky, svahy podle výškových bodů nebo procentního sklonu.
- Nastavitelný maximální sklon a postupná změna šířky vozovky.
- Sjednocené T a X křižovatky a kruhové objezdy s automatickými či vlastními rameny.
- Přechody, příjezdové stopčáry, odbočovací pruhy a šipky, zvýšené ostrůvky a dělicí pásy.
- Síť až 8 tras přes `/road stage`; úrovňová křížení se přepočítají společně.
- Napojení přes `/road attach` na rozpoznaný rovný úsek ze silničních bloků modu,
  včetně 0.1.0; zachování otevřeného pokračování, rozměrů a rytmu čar.
- Obruby a chodníky vznikají podél vnější hranice společné vozovky.
  Dělicí čáry se ukončují před středem křižovatky.
- Doplnění podloží, volitelné ohraničené zemní práce a kontrola změn světa
  mezi náhledem a potvrzením. Dávkovaná stavba a Undo zahrnují i podloží.
- 24 stavebních bloků s vlastními texturami a nástroj Silniční editor.

Instalace: oba mody (tento JAR a Fabric API) vlož do `mods` na klientovi
i serveru. Začni `/road`, získej nástroj a vyber povrchové bloky. Editor
vyžaduje Creative a OP úrovně 2.

Svahy a oblouky jsou tvořené standardními celými Minecraft bloky. Explicitní
křižovatky mají ramena ve stejné výšce. ALPHA nepodporuje mosty, mimoúrovňová
křížení, obecné rozpoznávání cizích povrchů ani claim mody. Výběr a historie vrácení se
neukládají po odpojení/restartu. Podrobná omezení jsou v README.

Ověřeno: 53 JUnit testů, tři vlastní integrační GameTests v Minecraftu 26.3
(a interní kontrolní test Fabricu), kontrola JSON definic, textur a obsahu JARu.
Grafický klient nebyl v rámci těchto kontrol spuštěn.

`SHA256SUMS.txt` obsahuje kontrolní součet instalačního JARu.
Toto je předběžné vydání v soukromém GitHub repozitáři; nejde o publikaci na CurseForge.
