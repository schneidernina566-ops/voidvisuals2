# VoidVisuals

Client-seitige Fabric-Mod für Minecraft 1.21.11 (Mojang-Mappings). Reine Kosmetik: kein ESP, kein X-Ray,
kein Wallhack, keine Gameplay-Vorteile.

Geplant sind 100 Features in 8 Kategorien (Texture-Mixer, HUD, Kampf-Optik, Partikel &
Welt, Items & Rendering, Kamera, Menüs & UI, Post-Processing & System) plus
Regenbogen-Nametag und optionale Mod-Erkennung (Features 101-104).

## Status

Alles in einem Durchlauf geschrieben, **ohne Build und ohne Spieltest**. Von den 100 geplanten
Features sind 46 umgesetzt, 13 genähert und 41 nicht umgesetzt (sie brauchen Mixins oder Shader,
die ohne Compiler nicht sicher zu schreiben sind). Details und Tests: [TESTLISTE.md](TESTLISTE.md).

Zusätzlich: `backend/` (Node.js, Mod-Erkennung, 10 Tests grün: `cd backend && npm test`).

## Wichtig: Der Mod-Code wurde nie kompiliert

Der Code wurde in einer Umgebung ohne Zugriff auf `maven.fabricmc.net` und Mojang-Server
geschrieben. Weder `./gradlew build` noch ein Abgleich mit den Yarn-Mappings war möglich.
Die Versionen in `gradle.properties` (Loader, Fabric API, Loom) stammen aus Web-Suchergebnissen,
nicht vom Fabric-Server. Aktuelle Werte stehen auf <https://fabricmc.net/develop>. Yarn gibt
es nur bis 1.21.11, deshalb nutzt das Projekt `loom.officialMojangMappings()`. Die Gradle-Version
muss zu Loom 1.14 passen (siehe fabricmc.net/develop).

Erste Schritte lokal:

```bash
git clone https://github.com/schneidernina566-ops/voidvisuals2.git
cd voidvisuals2
gradle wrapper --gradle-version <laut fabricmc.net/develop>   # erzeugt gradlew (fehlt im Repo)
./gradlew build                          # Fehler hier bitte melden/beheben
./gradlew runClient                      # Dev-Client starten
```

Stellen, die am ehesten Compile-Fehler machen (ab 1.21.6 vieles umbenannt):
`HudElementRegistry` (addLast, replaceElement), `KeyMapping.Category.register`, `KeyMappingHelper`,
`DeltaTracker.getGameTimeDeltaPartialTick`, `GuiGraphics.renderItem/fillGradient`,
`Inventory.getSelectedSlot`, `mc.services().sessionService().joinServer`, `mc.getFps`,
`PackRepository.setSelected`, `Options.updateResourcePacks`, `LivingEntity.getLastDamageSource`.
Die Screens fragen die Maus über GLFW ab (statt über die geänderten Input-Event-Signaturen).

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
