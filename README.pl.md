<p align="center">
  <img src="docs/images/icon.png" width="128" alt="Pszczoła z Minecrafta lecąca na tle błękitnego nieba">
</p>

# Beetastic

Jedna pszczoła z vanilli, wiele miodów: o tym, co zbierzesz, decydują kwiaty wokół ula.

[English](README.md) | **Polski**

![Minecraft 26.2](https://img.shields.io/badge/Minecraft-26.2-green)
![Loader: Fabric](https://img.shields.io/badge/loader-Fabric-beige)
![Licencja: MIT](https://img.shields.io/badge/licencja-MIT-blue)
[![Łączna liczba pobrań](https://img.shields.io/github/downloads/xEdziu/Beetastic/total?label=pobrania)](https://github.com/xEdziu/Beetastic/releases)

Beetastic to mod dla Fabrica, który dodaje pszczołom i miodowi trochę głębi, nie odbierając im klimatu vanilli. Nie
ma tu nowych gatunków pszczół ani nowych maszyn. Pszczoły latają do kwiatów tak jak zawsze, a miód w ulu bierze
charakter od nich. Posadź wokół pasieki chabry, a dostaniesz miód chabrowy; wymieszaj kwiaty, a wyjdzie zwykły
wielokwiatowy. Z miodu można też upiec miodownik albo uwarzyć miód pitny.

![Karta „Beetastic” w trybie kreatywnym: osiem butelek miodu, osiem plastrów, miodownik, dziewiętnaście miodów pitnych i almanach pszczelarza](docs/images/honey-items.png)

*Karta „Beetastic” w trybie kreatywnym: butelki i plastry ośmiu odmian, miodownik, miody pitne i almanach
pszczelarza.*

![Pełne ule i gniazda w kolorach dziewięciu miodów, a na prawym końcu niepełne ul i gniazdo](docs/images/honey-hives.png)

*Pełny ul i gniazdo pszczół mają kolor swojego miodu, tak samo jak kapiące z nich krople. Od lewej: miód
wielokwiatowy, mniszkowy, chabrowy, makowy, orchideowy, czosnkowy, margaretkowy, słonecznikowy i ciemny, a na końcu
jeszcze niepełne ul i gniazdo.*

## Co robi mod

### Skąd się bierze odmiana

Żeby ul się napełnił, pszczoły muszą pięć razy przynieść nektar, tak jak w vanilli. Beetastic pamięta, z jakiego
kwiatu pochodziła każda dostawa:

- jeśli co najmniej 3 z 5 dostaw pochodzą z jednego kwiatu z tabeli poniżej, ul daje tę odmianę;
- w przeciwnym razie daje miód wielokwiatowy, czyli zwykły miód z vanilli.

Liczy się kwiat z chwili, w której pszczoła kończy zapylać. Podmiana albo zniszczenie go, gdy pszczoła wraca do ula,
niczego nie zmienia.

### Miody

| Miód | Kwiat | Co daje wypicie butelki ponad zwykłą z vanilli | Rzadkość |
|---|---|---|---|
| mniszkowy | mlecz | więcej nasycenia (3,6 zamiast 1,2) | pospolity |
| chabrowy | chaber | Szybkość I, 10 s | pospolity |
| makowy | mak | licznik bezsenności od nowa: 3 dni bez fantomów | pospolity |
| orchideowy | niebieska orchidea | Oddech łodzika I, 10 s | niepospolity |
| czosnkowy | czosnek | Ognioodporność I, 6 s | niepospolity |
| margaretkowy | margaretka | Regeneracja I, 5 s | pospolity |
| słonecznikowy | słonecznik | Pośpiech I, 20 s | niepospolity |
| ciemny | witherowa róża w doniczce | usuwa obumieranie | rzadki |

Wszystkie pozostałe kwiaty, w tym tulipany, dają miód wielokwiatowy. Niepospolite i rzadkie miody mają inny kolor
nazwy. Opis butelki mówi, co daje jej wypicie.

Trzymaj witherową różę w doniczce: posadzona w ziemi zabija pszczoły (poza poziomem pokojowym).

### Zbiór

- **Szklana butelka** na pełnym ulu lub gnieździe: butelka miodu danej odmiany.
- **Nożyce**: plastry miodu tej odmiany, w jej kolorze.
- **Dozownik** z butelką lub nożycami: te same odmiany, które dostałby gracz.
- **Jedwabny dotyk**: przeniesiony ul lub gniazdo zachowuje nektar. Opis pełnego zdradza odmianę.

Cała reszta, czyli ule, ogniska, komparatory i same pszczoły, działa jak w vanilli.

### Przepisy

Butelka i plaster każdej odmiany pasują wszędzie tam, gdzie zwykłe: blok miodu, cukier, świeca, ul, woskowanie
miedzi. Dowolne cztery plastry, także mieszane, dają zwykły blok plastra miodu.

Odmiany, miodownik i miody pitne mają własną kartę „Beetastic” w trybie kreatywnym i można je znaleźć w tamtejszej
wyszukiwarce.

### Miodownik

Ciasto, które stawiasz i jesz po kawałku, tak jak to z vanilli. Pasuje każdy miód, wielokwiatowy i odmianowy,
a wychodzi zawsze to samo. Puste butelki i wiadro zostają u ciebie.

| | | |
|:-:|:-:|:-:|
| butelka miodu | wiadro mleka | butelka miodu |
| butelka miodu | jajko | butelka miodu |
| pszenica | pszenica | pszenica |

Ma 7 kawałków, a każdy przywraca 3 punkty głodu i 4,8 nasycenia. Nie da się w nim zatknąć świecy i jak każde ciasto
nie stackuje się, a po zniszczeniu nic z niego nie wypada.

![Ciasto z vanilli obok całego miodownika i dwóch nadjedzonych](docs/images/honey-cake.png)

*Dla porównania ciasto z vanilli, a dalej miodownik: cały i nadjedzony.*

### Miód pitny

Uwarz butelkę miodu z pszenicą w statywie alchemicznym. Miód pitny przejmuje odmianę miodu. Sproszkowany redstone
wydłuża potem działanie niektórych miodów pitnych, a jasnopył niektóre wzmacnia; można użyć tylko jednego z nich.

| Miód pitny | Podstawowy | Wydłużony (sproszkowany redstone) | Wzmocniony (jasnopył) |
|---|---|---|---|
| zwykły | Szczęście I, 1:30 | - | - |
| mniszkowy | 6 punktów głodu i 7,2 nasycenia | - | 6 punktów głodu i 12 nasycenia |
| chabrowy | Szybkość I, 1:30 | Szybkość I, 4:00 | Szybkość II, 0:45 |
| makowy | Noktowizja, 1:30, i działanie miodu makowego | Noktowizja, 4:00, i działanie miodu makowego | - |
| orchideowy | Oddech łodzika I, 1:30 | Oddech łodzika I, 4:00 | - |
| czosnkowy | Ognioodporność I, 1:30 | Ognioodporność I, 4:00 | - |
| margaretkowy | Regeneracja I, 0:22 | Regeneracja I, 0:45 | Regeneracja II, 0:11 |
| słonecznikowy | Pośpiech I, 1:30 | Pośpiech I, 4:00 | - |
| ciemny | Odporność I, 0:45 | Odporność I, 1:30 | - |

Szybkość, Noktowizja, Ognioodporność i Regeneracja trwają o połowę krócej niż po odpowiedniej miksturze, a Szczęście
ze zwykłego miodu pitnego jeszcze krócej. Miód pitny stackuje się do 16, można go pić z pełnym paskiem głodu i zostaje
po nim szklana butelka. W przeciwieństwie do miodu nie usuwa zatrucia, a ciemny miód pitny nie usuwa obumierania.

Każda butelka daje też na minutę **Rausz**:

- pierwsza nie ma żadnych skutków ubocznych;
- druga wypita w trakcie rauszu działa, ale przynosi mdłości;
- każda kolejna nic dobrego już nie daje: nie ma efektu miodu pitnego, są tylko dłuższe mdłości.

Rausz usuwa mleko.

Leje mogą teraz wkładać pszenicę do statywu alchemicznego. Jeśli automatyzujesz warzenie mikstur, odfiltruj pszenicę
z leja zasilającego slot składnika: pszenica, która tam trafi, zostaje i zatrzymuje statyw.

### Almanach pszczelarza

Książka o modzie, którą robi się z książki i dowolnego plastra miodu. Przepis odblokowuje się, gdy masz plaster albo
butelkę miodu. Po użyciu przeczytasz w niej:

- skąd się bierze odmiana;
- spis treści, którego pozycje przenoszą na właściwe strony;
- po stronie o każdym miodzie: jego kwiat, co daje wypicie miodu i co daje miód pitny z niego;
- jak bezpiecznie zbierać, jak uwarzyć miód pitny, co robi Rausz i jak upiec miodownik.

Kwiaty i efekty są odczytywane z gry, więc widać też zmiany wprowadzone przez datapack. Almanach stackuje się do 16,
mieści się w rzeźbionej biblioteczce i jest w karcie „Beetastic” w trybie kreatywnym.

### Osiągnięcia

Do zakładki „Rolnictwo” z vanilli dochodzi siedem osiągnięć:

| Osiągnięcie | Jak zdobyć |
|---|---|
| Z jednego kwiatu | zdobądź butelkę albo plaster miodu odmianowego |
| Koneser miodu | wypij wszystkie siedem odmian kwiatowych; ciemny miód nie jest potrzebny (wyzwanie, 50 punktów doświadczenia) |
| Z całym dobytkiem | przenieś ul lub gniazdo razem z nektarem |
| Miodowy sen | wypij miód makowy po trzech dniach bez snu |
| Na gorąco | wypij miód czosnkowy, płonąc |
| Ostrożnie z różą | zdobądź ciemny miód albo ciemny plaster |
| Płynne złoto | zdobądź butelkę miodu pitnego |

## Instalacja

To wersja beta. Przed użyciem **zrób kopię zapasową świata**.

1. Zainstaluj [Fabric Loader](https://fabricmc.net/use/) w wersji 0.19.3 lub nowszej dla Minecrafta 26.2 (Java 25).
2. Pobierz [Fabric API](https://modrinth.com/mod/fabric-api) dla Minecrafta 26.2.
3. Pobierz Beetastic ze strony [GitHub Releases](https://github.com/xEdziu/Beetastic/releases).
4. Włóż oba pliki jar do folderu `mods`.

W grze wieloosobowej mod musi być zainstalowany i na serwerze, i u każdego gracza.

[JEI](https://modrinth.com/mod/jei) i [REI](https://modrinth.com/mod/rei) są opcjonalne; patrz [Zgodność](#zgodność).

### Usunięcie moda

Bez Beetastic miody i plastry odmianowe tracą odmianę, a miód pitny, miodowniki i almanachy znikają. Po ponownej
instalacji stare butelki i plastry wyglądają na odmianowe, ale działają jak zwykłe.

## Zgodność

- **Sodium** 0.9.4: sprawdzone.
- **Paczki zasobów** zmieniające kolory miodu mogą zatrzeć różnice między odmianami, które wyglądają wtedy jak zwykły
  miód.
- **Kwiaty z innych modów** dają miód wielokwiatowy.
- **Shadery**: niesprawdzone.
- **JEI** (opcjonalny, sprawdzony w wersji 30.48.0.244): pokazuje, jak uwarzyć każdy miód pitny, i wymienia osobno
  wszystkie odmiany butelki miodu, plastra i miodu pitnego. Wyszukanie zastosowań odmiany pokazuje też receptury
  przyjmujące dowolny miód, w tym miody pitne innych odmian. Liczba kroków warzenia to „?”.
- **REI** (opcjonalny, sprawdzony w wersjach 26.2.820 i 26.2.821): pokazuje w swojej kategorii warzenia, jak uwarzyć
  każdy miód pitny, i wymienia osobno wszystkie odmiany butelki miodu, plastra i miodu pitnego. Wyszukanie zastosowań
  odmiany pokazuje też receptury przyjmujące dowolny miód, w tym miody pitne innych odmian. Poza Fabric API REI
  wymaga [Architectury API](https://modrinth.com/mod/architectury-api)
  i [Cloth Config](https://modrinth.com/mod/cloth-config).

## Dla programistów

Potrzebny jest JDK 25. Polecenia dla PowerShella, z `JAVA_HOME` wskazującym na JDK 25:

```powershell
.\gradlew.bat build                           # buduje moda; obejmuje serwerowe testy gry
.\gradlew.bat runGameTest                     # testy serwerowe, bez okna
.\gradlew.bat runGameTest -PnaturalTests      # także testy z prawdziwymi pszczołami i fantomami (wolniejsze, losowe)
.\gradlew.bat runClientGameTest               # test klienta, otwiera okno gry; nie należy do build
.\gradlew.bat runClientGameTest -Psodium      # to samo z Sodium, tylko do testów
.\gradlew.bat runClientGameTest -Pjei         # to samo z JEI oraz test wtyczki JEI
.\gradlew.bat runClientGameTest -Pjei=only    # tylko test wtyczki JEI
.\gradlew.bat runClientGameTest -Prei         # to samo z REI oraz test wtyczki REI
.\gradlew.bat runClientGameTest -Prei=only    # tylko test wtyczki REI
```

Dodaj `-Pjei` lub `-Prei` do `runClient`, żeby wypróbować wtyczkę w kliencie deweloperskim. Obie opcje można łączyć.

Test klienta zapisuje zrzuty ekranu w `build/run/clientGameTest/screenshots/`.

## Zgłaszanie błędów

Błędy zgłaszaj w [GitHub Issues](https://github.com/xEdziu/Beetastic/issues).

## Użycie AI

Przy tworzeniu tego moda użyto AI. Nie planuję publikować go na stronach z modami do Minecrafta, takich jak
CurseForge czy Modrinth.

## Licencja

Kod Beetastic i własne grafiki moda są udostępnione na licencji MIT, zobacz [LICENSE](LICENSE). Ikona i zrzuty ekranu
pokazują zawartość Minecrafta, która należy do Mojang i nie jest objęta tą licencją. Poza obrazkiem w ikonie mod nie
zawiera tekstur z Minecrafta.

To nie jest oficjalny produkt Minecraft. Nie został zatwierdzony przez Mojang ani Microsoft i nie jest z nimi
powiązany.
