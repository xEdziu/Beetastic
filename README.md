# Beetastic

Beetastic to utrzymana w stylu vanilla przebudowa pszczół i miodu z Minecrafta
dla Fabrica. Pszczoły wytwarzają różne odmiany miodu z kwiatów, które zapylają,
pozostając przy tym znajomymi pszczołami z vanilli.

Butelki i plastry miodu odmianowego znajdują się w osobnej karcie trybu
kreatywnego „Beetastic” (oraz w wyszukiwarce).

| Miód | Kwiat | Po wypiciu (ponad zwykłą butelkę) |
|---|---|---|
| mniszkowy | mlecz | więcej nasycenia (3,6 zamiast 1,2) |
| chabrowy | chaber | Szybkość I, 10 s |
| makowy | mak | licznik bezsenności od nowa: 3 dni bez fantomów |
| orchideowy | niebieska orchidea | Oddech łodzika I, 10 s |
| czosnkowy | czosnek | Ognioodporność I, 6 s |
| margaretkowy | margaretka | Regeneracja I, 5 s |
| słonecznikowy | słonecznik | Pośpiech I, 20 s |

Pozostałe kwiaty (np. tulipany) dają zwykły miód wielokwiatowy. Miody orchideowy, czosnkowy i słonecznikowy są
niepospolite (inny kolor nazwy).

Opis butelki pokazuje, co daje wypicie: efekty tak jak przy miksturach, a dla miodu mniszkowego i makowego
krótką linię tekstu.

Pełny ul lub gniazdo pokazuje kolor miodu swojej odmiany, a w opisie takiego
przedmiotu w ekwipunku widać także nazwę miodu.

## Osiągnięcia

Dochodzą do zakładki „Rolnictwo” z vanilli:

| Osiągnięcie | Jak zdobyć |
|---|---|
| Z jednego kwiatu | zdobądź butelkę albo plaster miodu odmianowego |
| Koneser miodu | wypij miód każdej z siedmiu odmian (wyzwanie, 50 punktów doświadczenia) |
| Z całym dobytkiem | przenieś ul lub gniazdo razem z nektarem (Jedwabny Dotyk) |
| Miodowy sen | wypij miód makowy po trzech dniach bez snu |
| Na gorąco | wypij miód czosnkowy, płonąc |

## Instalacja

To wersja beta – przed użyciem warto zrobić kopię zapasową świata.

1. Zainstaluj [Fabric Loader](https://fabricmc.net/use/) w wersji 0.19.3 lub nowszej dla Minecrafta 26.2.
2. Pobierz [Fabric API](https://modrinth.com/mod/fabric-api) dla Minecrafta 26.2.
3. Włóż pliki jar Fabric API i Beetastic do folderu `mods`.

Mod musi być zainstalowany zarówno u gracza (klient), jak i na serwerze.

## Rozwój
- Minecraft 26.2
- Fabric Loader i Fabric API
- JDK 25

## Testy

Polecenia dla PowerShella, z `JAVA_HOME` wskazującym na JDK 25:

```powershell
.\gradlew.bat runGameTest        # testy serwerowe, bez okna; uruchamiane też przez build i check
.\gradlew.bat runGameTest -PnaturalTests  # dodatkowo testy z prawdziwymi pszczołami i fantomami (ok. 20 s dłużej)
.\gradlew.bat runClientGameTest  # test klienta, otwiera okno gry; nie należy do build
.\gradlew.bat runClientGameTest -Psodium  # to samo z Sodium (z Modrinth, tylko do testów i uruchomień deweloperskich)
```

Testy `-PnaturalTests` niczego nie przyspieszają sztucznie: pszczoły same znajdują kwiat, zapylają i wracają do ula
(każdy kwiat, pełny ul z jednego kwiatu, dwa kwiaty naraz, witherowa róża), a fantomy przywołuje mechanizm gry przed
i po wypiciu miodu makowego. Są losowe i dłuższe, więc nie należą do zwykłego `build` ani do CI.

Test klienta zapisuje zrzuty ekranu w `build/run/clientGameTest/screenshots/`.

## Licencja

MIT. Zobacz `LICENSE`.
