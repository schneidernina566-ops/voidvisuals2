# VoidVisuals

Client-seitige Fabric-Mod für Minecraft 1.21.4. Reine Kosmetik: kein ESP, kein X-Ray,
kein Wallhack, keine Gameplay-Vorteile.

Geplant sind 100 Features in 8 Kategorien (Texture-Mixer, HUD, Kampf-Optik, Partikel &
Welt, Items & Rendering, Kamera, Menüs & UI, Post-Processing & System) plus
Regenbogen-Nametag und optionale Mod-Erkennung (Features 101-104).

## Status

| Phase | Inhalt | Stand |
|---|---|---|
| 0 | Setup, Feature-Registry, Config, Profile, Theme, Logging | Code geschrieben, **Build noch nicht geprüft** |
| 1 | Texture-Mixer (Features 1-15) | offen |
| 2 | HUD und Menüs (16-30, 81-90) | offen |
| 3 | Kampf, Partikel, Welt (31-55) | offen |
| 4 | Items, Kamera, Post-Processing, Profile (56-80, 91-100) | offen |
| 5 | Nametag und Mod-Erkennung inkl. Backend (101-104) | offen |

## Wichtig: Phase 0 wurde nie kompiliert

Der Code wurde in einer Umgebung ohne Zugriff auf `maven.fabricmc.net` und Mojang-Server
geschrieben. Weder `./gradlew build` noch ein Abgleich mit den Yarn-Mappings war möglich.
Die Versionen in `gradle.properties` (Yarn, Loader, Fabric API, Loom) stammen aus dem
Gedächtnis. Aktuelle Werte stehen auf <https://fabricmc.net/develop>.

Erste Schritte lokal:

```bash
git clone https://github.com/schneidernina566-ops/voidvisuals2.git
cd voidvisuals2
gradle wrapper --gradle-version 8.11.1   # erzeugt gradlew (fehlt im Repo)
./gradlew build                          # Fehler hier bitte melden/beheben
./gradlew runClient                      # Dev-Client starten
```

Zu den Stellen, die am ehesten angepasst werden müssen: `RenderTickCounter.getTickDelta`,
`HudRenderCallback`, der `KeyBinding`-Konstruktor und `MathHelper.hsvToRgb`.

## Aufbau

```
dev.voidvisuals
├── VoidVisualsClient        Einstiegspunkt, Hotkey, Speichern beim Beenden
├── feature/                 Feature (Basisklasse), FeatureRegistry, Settings, Category
├── config/                  ConfigManager (JSON), ProfileManager (Profile + Hotkey)
└── theme/                   Theme (Farben, Rundung, Animationstempo, Regenbogen)
```

* Jedes Feature ist eine eigene Klasse. Wirft es in `onEnable`, `onTick` oder `onRender`,
  wird nur dieses Feature deaktiviert und im Log gemeldet.
* Einstellungen liegen in `config/voidvisuals/` (`config.json`, `profiles/NAME.json`).
* Neue Features werden in `VoidVisualsClient.onInitializeClient()` registriert.
