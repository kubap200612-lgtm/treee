# Realistyczne Drzewa (RealTrees) – Fabric 1.21.4 – by CreatorS

## Co robi mod
- **Nowe drzewa** – wszystkie główne gatunki (dąb, brzoza, świerk, sosna, dżungla, akacja, ciemny dąb, wiśnia, dąb bagienny)
  są generowane proceduralnie: prawdziwe gałęzie, korzenie wystające z ziemi, pochylone pnie, korony z kępami liści.
  Każde drzewo jest inne (dąb ma 4 style: klasyczny, rozłożysty, wysmukły i stary potężny dąb 2x2).
  Działa w nowych chunkach **i przy sadzonkach**.
- **Jabłka na dębach** – rosną pod liśćmi (3 etapy: zielone → rumiane → czerwone). PPM = zbiór, mączka kostna przyspiesza.
  Przejrzałe jabłka same spadają.
- **Kakao na drzewach tropikalnych** – zawsze rośnie na pniach drzew z dżungli + pnącza.
- **Fizyka ścinania** – zetnij pień, a wszystko nad nim przewraca się w stronę, w którą patrzysz (z liśćmi!).
  Spadające kłody ranią moby pod spodem. Shift = zwykłe ścinanie bez przewracania.
  Wyłączenie: `/gamerule realTreesFalling false`.
- **Kora** – korowanie pnia siekierą daje kawałki kory, 4 kawałki = Blok kory. Blok kory + pnącze/mech = Omszała kora.
- **Huby** – rosną na starych pniach (szczególnie brzozy i stare dęby), można je zbierać.
- **Dziuple wiewiórek** – w pniach dębów, brzóz i świerków. PPM w otwór = żołędzie, orzechy laskowe, czasem błyskotka.
  Po czasie dziupla znów się zapełnia. Żołądź można zjeść albo posadzić (wyrośnie dąb).
- **Od CreatorS**: omszałe podstawy starych drzew, zwalone omszałe kłody w lasach (z mchem, grzybami i hubami),
  liście spadające z koron (w kolorze biomu, czasem pożółkłe), gniazda pszczół w nowych drzewach.

## Budowanie (GitHub Actions – tak jak poprzednie mody)
1. Wrzuć całą zawartość tego folderu do repozytorium na GitHubie (razem z ukrytym folderem `.github`).
2. Zakładka **Actions** → workflow **Build RealTrees** uruchomi się sam (albo kliknij *Run workflow*).
3. Po zakończeniu pobierz artefakt **RealTrees-jar** → w środku `RealTrees-1.0.0.jar` (bez `-sources`).
4. Wrzuć do `mods/` razem z **Fabric API**.

Uwaga: nowe drzewa pojawiają się w **nowo generowanych** chunkach (stare zostają jak były) i z sadzonek.
