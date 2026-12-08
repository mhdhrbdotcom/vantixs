# Vantix (Fabric, Minecraft 1.21.11)

Klient z menu ClickGUI, HUD, profilami konfiguracji i ponad 120 modulami.

## Instalacja (gotowy plik)
1. Zainstaluj Fabric Loader 0.18.2+ dla Minecrafta 1.21.11 (Fabric Installer, fabricmc.net).
2. Do `.minecraft/mods` wrzuc `vantix-client-1.0.0.jar` oraz Fabric API 0.141.5+1.21.11.
3. Uruchom profil `fabric-loader-1.21.11`. **Prawy Shift** otwiera menu, `/vx` tez.

## Kompilacja
- Lokalnie (JDK 21): `gradle wrapper --gradle-version 9.2.1`, potem `./gradlew build`; wynik: `build/libs/vantix-client-1.0.0.jar`.
- GitHub Actions: workflow `.github/workflows/build.yml` buduje projekt i wystawia artefakt `hx-client-jar`.

## Struktura (src/main/java/dev/vantix)
| Pakiet | Zawartosc |
|---|---|
| `core` | punkt wejscia `Vantix`, komendy |
| `module` | `Module`, `ModuleManager`, `Category`, `Registry` (refleksyjne ladowanie grup) |
| `modules` | grupy modulow (Combat, Movement, Player, World, Exploit, Render, Misc, Utility, HUD, Option, Packet) |
| `settings` | Bool, Slider, Mode (dropdown), Multi, Color, Bind, Text + zapis JSON |
| `config` | profile, eksport/import przez schowek, reset |
| `gui` | `VantixScreen`, `HudEditorScreen`, motyw, ustawienia GUI |
| `hud` | `HudModule`, renderer, powiadomienia |
| `render` | `Draw` (zaokraglone prostokaty, gradienty), `Icons` |
| `event` | prosta szyna zdarzen |
| `util` | `Keys` (GLFW), `Anim`, `ColorUtil`, `Game` |

## Gdy kompilacja zglosi blad w jednym pliku
Grupy modulow ladowane sa refleksyjnie. Jesli blad dotyczy pliku `OptionModules`, `ExtraHudModules` lub `PacketModules`
(uzywaja mniej pewnych metod Minecrafta), usun ten plik - reszta klienta dziala bez niego.
