# Beetastic

Beetastic to utrzymana w stylu vanilla przebudowa pszczół i miodu z Minecrafta
dla Fabrica. Pszczoły wytwarzają różne odmiany miodu z kwiatów, które zapylają,
pozostając przy tym znajomymi pszczołami z vanilli.

Butelki i plastry miodu odmianowego znajdują się w osobnej karcie trybu
kreatywnego „Beetastic” (oraz w wyszukiwarce).

Miód mniszkowy syci bardziej niż zwykły, a chabrowy daje na chwilę Szybkość.
Pełny ul lub gniazdo pokazuje kolor miodu swojej odmiany, a w opisie takiego
przedmiotu w ekwipunku widać także nazwę miodu.

## Rozwój
- Minecraft 26.2
- Fabric Loader i Fabric API
- JDK 25

## Testy

Polecenia dla PowerShella, z `JAVA_HOME` wskazującym na JDK 25:

```powershell
.\gradlew.bat runGameTest        # testy serwerowe, bez okna; uruchamiane też przez build i check
.\gradlew.bat runClientGameTest  # test klienta, otwiera okno gry; nie należy do build
.\gradlew.bat runClientGameTest -Psodium  # to samo z Sodium (z Modrinth, tylko do testów i uruchomień deweloperskich)
```

Test klienta zapisuje zrzuty ekranu w `build/run/clientGameTest/screenshots/`.

## Licencja

CC0-1.0. Zobacz `LICENSE`.
