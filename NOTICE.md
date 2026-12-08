# NOTICE

Vantix jest napisany od zera. Zaden kod, grafika ani zasob z analizowanych plikow .jar
(CatLean, BK-Client) nie zostal skopiowany ani zdekompilowany do tego projektu.
Z analizy wziete zostaly wylacznie ogolne pomysly na architekture (podzial na moduly, ustawienia,
kategorie, HUD, profile) - sa to idee, nie kod.

Gdyby w przyszlosci do projektu trafil kod z innego projektu na licencji MIT, nalezy dolaczyc
jego informacje o prawach autorskich i tekst licencji w tym pliku.

Uzywane biblioteki (dostarczane przez Minecrafta / Fabrica): Gson, Brigadier, SLF4J, LWJGL (GLFW), Fabric API.

## Informacje o BK-Client (MIT)
Nazwy i domyslne wartosci ustawien modulu AutoTrap (Blocks, Range 5.5, Blocks Per Tick 4, Place Delay 0, Switch, Place Order,
Place Hit Point, Trap Mode, Ignore Spectators, Include Invisibles, Ignore Moving, Cancel In Screens, Through walls, Instant, Swing)
zostaly odczytane z analizy BK-Client-Full 3.1.3. Kod modulu jest napisany od zera. Plik `LICENSE_BK-Client-Full` w jarze zawiera
licencje MIT (Copyright (c) 2026 bkubiakdev), natomiast `fabric.mod.json` deklaruje `LicenseRef-Proprietary` - sprzecznosc nie zostala
rozstrzygnieta, dlatego kod BK nie zostal kopiowany. Tekst licencji MIT autora jest w `THIRD_PARTY_NOTICES.md`.
