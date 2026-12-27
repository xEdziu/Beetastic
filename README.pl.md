<p align="center">
  <img src="docs/images/icon.png" width="128" alt="Pszczoła z Minecrafta lecąca na tle błękitnego nieba">
</p>

# Beetastic

Jedna pszczoła z vanilli, wiele miodów: o tym, co zbierzesz, decydują kwiaty wokół ula.

[English](README.md) | **Polski**

![Minecraft 26.2](https://img.shields.io/badge/Minecraft-26.2-green)
![Loader: Fabric](https://img.shields.io/badge/loader-Fabric-beige)
![Licencja: MIT](https://img.shields.io/badge/licencja-MIT-blue)

Beetastic to mod dla Fabrica, który dodaje pszczołom i miodowi trochę głębi, nie odbierając im klimatu vanilli. Nie
ma tu nowych gatunków pszczół ani nowych maszyn. Pszczoły latają do kwiatów tak jak zawsze, a miód w ulu bierze
charakter od nich. Posadź wokół pasieki chabry, a dostaniesz miód chabrowy; wymieszaj kwiaty, a wyjdzie zwykły
wielokwiatowy.

![Butelki i plastry ośmiu rodzajów miodu, każdy we własnym kolorze](docs/images/honey-items.png)

*Butelki i plastry. Podpisy po angielsku, od lewej: wielokwiatowy („vanilla”), mniszkowy, chabrowy, makowy,
orchideowy, czosnkowy, margaretkowy i słonecznikowy.*

![Pełne ule i gniazda z miodem w kolorze każdej odmiany](docs/images/honey-hives.png)

*Pełny ul i gniazdo pszczół mają kolor swojego miodu, tak samo jak kapiące z nich krople. Odmiany w tej samej
kolejności co wyżej.*

![Pełne ule i gniazda z trzema rodzajami miodu obok jeszcze niepełnego ula i gniazda](docs/images/full-hives.png)

*Od lewej: miód wielokwiatowy, mniszkowy i chabrowy, a na końcu jeszcze niepełne ul i gniazdo (poziom 4 z 5),
na których nie widać miodu.*

## Co robi mod

### Skąd się bierze odmiana

Żeby ul się napełnił, pszczoły muszą pięć razy przynieść nektar, tak jak w vanilli. Beetastic pamięta, z jakiego
kwiatu pochodziła każda dostawa:

- jeśli co najmniej 3 z 5 dostaw pochodzą z jednego kwiatu z tabeli poniżej, ul daje tę odmianę;
- w przeciwnym razie daje miód wielokwiatowy, czyli zwykły miód z vanilli.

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

Wszystkie pozostałe kwiaty, w tym tulipany, dają miód wielokwiatowy. Niepospolite miody mają inny kolor nazwy. Opis
butelki mówi, co daje jej wypicie.

### Zbiór

- **Szklana butelka** na pełnym ulu lub gnieździe: butelka miodu danej odmiany.
- **Nożyce**: plastry miodu tej odmiany, w jej kolorze.
- **Dozownik** z butelką lub nożycami: te same odmiany, które dostałby gracz.
- **Jedwabny dotyk**: przeniesiony ul lub gniazdo zachowuje nektar. Opis pełnego zdradza odmianę.

Cała reszta, czyli ule, ogniska, komparatory i same pszczoły, działa jak w vanilli.

### Przepisy

Butelka i plaster każdej odmiany pasują wszędzie tam, gdzie zwykłe: blok miodu, cukier, świeca, ul, woskowanie
miedzi. Dowolne cztery plastry, także mieszane, dają zwykły blok plastra miodu.

Odmiany mają własną kartę „Beetastic” w trybie kreatywnym i można je znaleźć w tamtejszej wyszukiwarce.

### Osiągnięcia

Do zakładki „Rolnictwo” z vanilli dochodzi pięć osiągnięć:

| Osiągnięcie | Jak zdobyć |
|---|---|
| Z jednego kwiatu | zdobądź butelkę albo plaster miodu odmianowego |
| Koneser miodu | wypij wszystkie siedem odmian (wyzwanie, 50 punktów doświadczenia) |
| Z całym dobytkiem | przenieś ul lub gniazdo razem z nektarem |
| Miodowy sen | wypij miód makowy po trzech dniach bez snu |
| Na gorąco | wypij miód czosnkowy, płonąc |

## W przygotowaniu (0.2)

Te rzeczy są już zaimplementowane i trafią do 0.2. **Nie ma ich w obecnej becie**:

- **Miodownik**, stawiane ciasto z butelek miodu, pszenicy, jajka i mleka.
- **Miód pitny**, warzony w statywie alchemicznym z miodu i pszenicy. Jego efekty trwają o połowę krócej niż
  w miksturach, stackuje się do 16, a każda butelka daje Rausz: pij dalej, a zrobi ci się niedobrze.
- **Ciemny miód** z witherowej róży w doniczce, bo róża posadzona w ziemi zabija pszczoły (poza poziomem pokojowym).

## Instalacja

To wersja beta. Przed użyciem **zrób kopię zapasową świata**.

1. Zainstaluj [Fabric Loader](https://fabricmc.net/use/) w wersji 0.19.3 lub nowszej dla Minecrafta 26.2 (Java 25).
2. Pobierz [Fabric API](https://modrinth.com/mod/fabric-api) dla Minecrafta 26.2.
3. Pobierz Beetastic ze strony [GitHub Releases](https://github.com/xEdziu/Beetastic/releases).
4. Włóż oba pliki jar do folderu `mods`.

W grze wieloosobowej mod musi być zainstalowany i na serwerze, i u każdego gracza.

## Zgodność

- **Sodium** 0.9.4: sprawdzone.
- **Paczki zasobów** zmieniające kolory miodu mogą zatrzeć różnice między odmianami, które wyglądają wtedy jak zwykły
  miód.
- **Kwiaty z innych modów** dają miód wielokwiatowy.
- **Shadery**: niesprawdzone.

## Dla programistów

Potrzebny jest JDK 25. Polecenia dla PowerShella, z `JAVA_HOME` wskazującym na JDK 25:

```powershell
.\gradlew.bat build                           # buduje moda; obejmuje serwerowe testy gry
.\gradlew.bat runGameTest                     # testy serwerowe, bez okna
.\gradlew.bat runGameTest -PnaturalTests      # także testy z prawdziwymi pszczołami i fantomami (wolniejsze, losowe)
.\gradlew.bat runClientGameTest               # test klienta, otwiera okno gry; nie należy do build
.\gradlew.bat runClientGameTest -Psodium      # to samo z Sodium, tylko do testów
```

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
