Dejvax Road Builder **0.1.0 ALPHA** — Automatic Road Construction.

Minecraft Java **26.3** · Fabric Loader **0.20.1+** · Fabric API **0.170.0+26.3** · Java **25+**.

- 13 silničních bloků s originálními texturami: 3 asfalty, bílé a žluté značení
  pro každý asfalt, obrubník, dlaždice, krajnice a vpusť.
- Výběr 2–16 bodů a rovné i jednoduché lomené trasy v jedné výšce.
- Klikací editor `/road`, pět předvoleb, šířka vozovky, počet pruhů,
  šířka chodníků, materiál a značení.
- Náhled pomocí částic a výslovné potvrzení stavby.
- Dávkovaná stavba a vrácení poslední stavby v aktuální relaci.
- Kontroly hranic světa, chunků, vestavěné ochrany, kapalin, bloků s daty a
  pevných překážek nad silnicí.

Instalace: oba mody (tento JAR a Fabric API) vlož do `mods` na klientovi
i serveru. Začni `/road`, získej nástroj a vyber povrchové bloky. Editor
vyžaduje Creative a OP úrovně 2.

ALPHA nahrazuje povrchovou vrstvu, neprovádí zemní práce a nepodporuje stoupání,
oblouky, automatické křižovatky ani claim mody. Výběr a historie vrácení se
neukládají po odpojení/restartu. Podrobná omezení jsou v README.

Ověřeno: 22 JUnit testů, dvě vlastní integrační GameTests v Minecraftu 26.3
(a interní kontrolní test Fabricu), kontrola JSON definic, textur a obsahu JARu.
Grafický klient nebyl v rámci těchto kontrol spuštěn.

`SHA256SUMS.txt` obsahuje kontrolní součet instalačního JARu.
Toto je předběžné vydání v soukromém GitHub repozitáři; nejde o publikaci na CurseForge.
