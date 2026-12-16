# VoidVisuals

Client-seitige Fabric-Mod für Minecraft 1.21.11 (Mojang-Mappings). Reine Kosmetik: kein ESP, kein X-Ray,
kein Wallhack, keine Gameplay-Vorteile.

Geplant sind 100 Features in 8 Kategorien (Texture-Mixer, HUD, Kampf-Optik, Partikel &
Welt, Items & Rendering, Kamera, Menüs & UI, Post-Processing & System) plus
Regenbogen-Nametag und optionale Mod-Erkennung (Features 101-104).

## Status

`./gradlew build` läuft grün (Minecraft 1.21.11, Mojang-Mappings, Loom 1.14, Gradle 9.2, Fabric API
0.141.3). Der Code **kompiliert also gegen die echten APIs**, wurde aber **noch nie im Spiel gestartet**.
Ob Effekte, Screens und der Texture-Mixer zur Laufzeit funktionieren, zeigt erst `./gradlew runClient`.

Von den 100 geplanten Features sind 46 umgesetzt, 13 genähert und 41 nicht umgesetzt (sie brauchen
Mixins oder Shader). Details und Tests: [TESTLISTE.md](TESTLISTE.md).

Der Texture-Mixer hat 20 Unit-Tests (`./gradlew test`, alle grün): Blend-Modi, Masken, Farbanpassung,
Override, Export als gültiges Pack, Cache, Undo/Redo, Presets, Import. Das Pack-Format 75 wurde gegen
die Minecraft-1.21.11-Jar geprüft.

Zusätzlich: `backend/` (Node.js, Mod-Erkennung, 10 Tests grün: `cd backend && npm test`).

## Bauen und starten

```bash
./gradlew build        # erzeugt build/libs/voidvisuals-0.1.0.jar
./gradlew runClient    # Dev-Client starten (braucht Grafikausgabe)
```

Bekannte Laufzeit-Risiken (kompilieren, aber ungetestet): `HudElementRegistry.replaceElement` fürs
Crosshair, `mc.services().sessionService().joinServer` in der Mod-Erkennung, und der Pack-Reload (`PackRepository.setSelected`, `Options.updateResourcePacks`).
Die Screens fragen die Maus über GLFW ab, nicht über die Input-Event-Klassen.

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

## Auto-Updater

Bei jedem Push auf `main` baut GitHub Actions die Mod mit der Version `0.1.<Build-Nummer>` und
veroeffentlicht sie als Release. Im Spiel: Menue (Rechts-Shift), oben rechts auf den Update-Knopf klicken.

- Die Mod prueft beim Betreten einer Welt (danach alle 6 Stunden) auf neue Versionen und meldet sie im Chat.
- Der Knopf laedt die neue Jar als `voidvisuals-update.pending` in den `mods`-Ordner, prueft sie
  (Jar-Format, Mindestgroesse, SHA-256 von GitHub) und tauscht sie aus, sobald Minecraft beendet ist.
  Danach Minecraft neu starten.
- Es wird nie ohne Klick installiert.
- **Das Repo muss oeffentlich sein.** Bei einem privaten Repo bekommt das Spiel von GitHub ein 404.
- In der Entwicklungsumgebung (`runClient`) gibt es kein Self-Update.
- Getestet gegen einen lokalen Server (8 Tests: Suche, Versionsvergleich, Download, falsche Pruefsumme,
  Austausch nach Prozessende). Nicht getestet: echter GitHub-Download und Windows-PowerShell-Helfer.

## Menue-Design (Void-Theme)

Rechts-Shift öffnet die Startseite. Alle Seiten teilen eine Leiste: **Module, Cosmetics, Texturen, Presets, Einstellungen**. **Strg+K** öffnet die Befehlspalette
(Seiten, Aktionen und alle Features, Enter startet den ersten Treffer).

- Design-Tokens in `gui/Ui.java` (Farben, 4-px-Abstände, Easing). Akzentfarbe Standard `#9D4EDD`, per Theme änderbar.
- Beim Öffnen: Einblenden, Zoom-Pop, Schimmer über das Fenster, gestaffeltes Einblenden der Knöpfe, Titel mit Buchstabenwelle.
- Animierte Hintergründe: Nebula, Aurora, Grid, Embers (Einstellungen > Hintergrund). Animationen lassen sich abschalten.
- Knöpfe haben Hover, Gedrückt, Tastatur-Fokusring und Zustand ohne reine Farbe (Schalter zeigen AN/AUS als Text).
- **Presets**: Profile speichern, laden, löschen; Export und Import als JSON über die Zwischenablage (Datei mit `mod`, `version`, `features`).
- Tasten ändern: Einstellungen > Tasten (auch unter Optionen > Steuerung > VoidVisuals).
- Nicht gebaut: UI-Skalierung 80-125 % (das Menü folgt der GUI-Skalierung von Minecraft) und eine Sprachauswahl (Menütexte sind deutsch; nur die Tastennamen gibt es auf deutsch und englisch).
- Nur kompiliert und per Unit-Test geprüft (Preset-Format), im Spiel noch nicht angesehen.

## Startseite

Spielervorschau links, Titel mit "Weiter", "Texture-Mixer" und "HUD-Editor" in der Mitte, rechts Karten (Features, Texturen, Tasten, Look, Update, Hilfe), Suche oben rechts.

## Texturen-Ansicht

Start > TEXTUREN (oder Taste M): links Kategorien in Abschnitten (KAMPF, BLOECKE, WELT, OBERFLAECHE, MEHR) mit Zaehler "geaendert/gesamt",
in der Mitte die Vorschau und ein Raster mit allen Packs, die das gewaehlte Asset enthalten (plus "Vanilla"). Mit `<` `>` wechselt man das Asset,
Klick waehlt ein Pack, **Anwenden** schreibt die Auswahl als Override ins Mix-Pack und laedt die Ressourcen neu. "Verwerfen" nimmt die Auswahl zurueck.
Das Mausrad scrollt die Kategorien bzw. das Raster. Die Ebenen-Ansicht (Deckkraft, Blend-Modi, Farben) bleibt ueber "Ebenen (erweitert)" erreichbar.
Packs kommen aus dem Ordner `resourcepacks`. Nur kompiliert, im Spiel nicht angesehen. Die Kategorisierung und die Mischlogik sind in Unit-Tests abgedeckt.

## Stern am Nametag (Logo)

Das VoidVisuals-Logo (Stern, Bitmap-Schrift `assets/voidvisuals/font/logo.json`) steht vor dem Nametag. Bei dir selbst immer (auch dein eigener Name in der 3. Person),
bei anderen nur, wenn die Mod-Erkennung sie als VoidVisuals-Nutzer kennt. **Dafuer muss ein Backend laufen** (`backend/`, Node 22, README dort) und bei allen
Nutzern unter "Mod-Nutzer & Nametag" die Backend-URL eingetragen sein. Ohne Backend gibt es in Minecraft keinen Weg, dass sich Mod-Nutzer gegenseitig erkennen.
Das Zeichnen laeuft ueber einen Mixin (`AvatarRendererMixin`, `require = 0`). Die Mixin-Ziele sind ueber die Refmap gegen die echten Intermediary-Namen aufgeloest
(build.gradle: `loom.mixin.useLegacyMixinAp = true`). Im Spiel noch nicht gesehen.

## Cosmetics

Start > Cosmetics: 29 Stücke in vier Plätzen (je eines aktiv), mit Live-Vorschau der Figur.
- **Flügel (8):** Engel, Dämon, Schmetterling, Drache, Void, Kristall, Cyber, Phönix (die leuchtenden schlagen)
- **Kopf (13):** Heiligenschein, Krone, Teufelshörner, Katzenohren, Hasenohren, Weihnachtsmütze, Zylinder, schwebender Stern, Kopfhörer, Zauberhut, Stirnband, Antenne, Blumenkranz
- **Gesicht (3):** Sonnenbrille, Schnurrbart, Augenklappe
- **Rücken (5):** Rucksack, Jetpack, Schwert, Schild, Fuchsschwanz
- **Auren (10, Feature "Aura"):** Flammen, Seelen, End-Rod, Herzen, Verzauberung, Regenbogen, Void, Glut, Frost, Nebel
- **Eigener Umhang (Feature "Eigener Umhang"):** Generator (6 Muster, 2 Farben, Variante) oder PNG aus `config/voidvisuals/capes/` (mindestens 22 x 17 Pixel, höchstens 1024 x 1024 und 1 MB). Nur auf deinem Bildschirm sichtbar.

Die Modelle sind aus einfarbigen Quadern gebaut (`CosmeticModels`), gezeichnet von einem Render-Layer (`CosmeticLayer`), der per Mixin am Avatar-Renderer hängt.
Andere Mod-Nutzer sehen deine Auswahl über das Backend (Feld `style.cosmetics`, serverseitig gegen eine feste id-Form geprüft, im Client gegen den Katalog). Das Backend ist nicht gehostet.
Nicht im Spiel gesehen: Position, Größe und Schlagrichtung der Flügel und Teile sind nach den Modell-Koordinaten gesetzt und müssen im Spiel kontrolliert werden.
Mit Elytra oder Cape überlagern sich Flügel und Rucksack. Der eigene Umhang ersetzt die Umhang-Textur deiner Haut; ob Minecraft ihn mit Rüstung wie gewohnt ausblendet, ist ungeprüft.

## Kill-Effekte und weitere Effekte

Alles rein optisch oder akustisch und nur für dich sichtbar bzw. hörbar. Nichts davon ändert Spielwerte.

| Feature | Was es tut |
|---|---|
| Kill-Effekt | Partikel-Muster am besiegten Gegner. 10 Stile (Seelen, Feuerwerk, Blitz-Funken, Totem, Herzen, Flammen, Eis, Kirschblüten, Konfetti, Explosion) und 5 Muster (Säule, Ring, Spirale, Burst, Fontäne). Bei Multi-Kills verstärkt. |
| Kill-Banner | Großer Schriftzug mit Titel (KILL, DOUBLE KILL, TRIPLE KILL ... RAMPAGE) und Name des Gegners. |
| Kill-Flash | Kurzer Farbblitz über den Bildschirm. |
| Kill-Sound | Eigener Ton, wird bei Multi-Kills höher. |
| Hit-Marker | Kleines X am Fadenkreuz, rot bei Kills. |
| Kill-Zähler | HUD-Zeile: Kills gesamt und Serie ohne Tod. |
| Aura | Umlaufende Partikel um deinen Spieler. |
| Farbspur | Regenbogen- oder Einfarb-Spur beim Laufen. |
| Level-Up-Effekt | Funken-Spirale beim XP-Level-Aufstieg. |
| Respawn-Effekt | Totem-Säule beim Respawn. |

Ein Multi-Kill ist eine Serie von Kills mit höchstens 4 Sekunden Abstand. Ein eigener Tod setzt die Serie zurück.
Standardmäßig an: Kill-Effekt, Kill-Banner, Hit-Marker.

## Kampf-Module

Alles ist clientseitig und ändert keine Spielwerte. Es gibt kein ESP, kein X-Ray, keine Reichweiten- oder Klick-Hilfen.

| Feature | Was es tut |
|---|---|
| Kill-Effekte Extra | 17 animierte Effekte: Blitz und Donner, Grabstein (mit Namen in der Action-Bar), Regenbogen-Feuerwerk, Flammenspirale, Herzring, Rauchsäule, Explosion (harmlos), Staubwolke, aufsteigende Seelen, Totem-Burst, Doppel-Helix, Lichtstrahl, Blut-Splash, expandierender Ring und drei Void-Effekte (Schwarzes Loch, Portal-Riss, Schatten-Wisps). Größe, Dauer, Lautstärke, "Auch bei Mobs", "Vorschau abspielen". |
| Hit-Sounds | Ton bei Treffer und bei Kill: 6 eingebaute oder eine eigene **WAV**-Datei aus `config/voidvisuals/sounds/`, mit Lautstärke, Tonhöhe und zufälliger Variation. OGG wird nicht unterstützt. |
| Schadenszahlen | Schwere Treffer (einstellbare Schwelle) erscheinen größer und in anderer Farbe. |
| Combo-Zähler | Treffer in Folge (3 s Fenster), zeigt die beste Combo. |
| Kill-Sound | Tonhöhe steigt mit der Serie. |
| PvP-HUD | Totems, Kristalle, Goldäpfel, Perlen. Gelb bei 1, rot bei 0. |
| Totem-Warnung | "NO TOTEM" und zwei Pieptöne, wenn dir das Totem fehlt (Zweithand oder ganzes Inventar). |
| Rüstungs-Alarm | Warnung unter einer einstellbaren Haltbarkeit (Standard 10 %). |
| Totem-Pop-Zähler | Zählt verbrauchte Totems pro Spieler, mit Chat-Zeile. Mixin auf `handleEntityEvent` (Status 35). |
| Gegner-HUD | Name und Leben des Ziels, das du gerade anschaust. |
| Kill-Tracker | K/D, Kills, Tode, beste Serie. Sitzung oder gesamt (gespeichert in `config/voidvisuals/stats.json`). |
| CPvP-Klarheit | Totem- und Explosions-Ton stumm, Totem-Animation, Feuer-, Wasser-, Kürbis- und Pulverschnee-Overlay ausblenden. |
| Partikel-Filter | Obergrenze pro Tick, Explosionen, Rauch, Flammen aus. |
| Helligkeit | 10-100 % (Maximum ist die normale Minecraft-"Strahlend"-Stufe), stellt beim Ausschalten zurück. |
| FPS-Boost | VSync, FPS-Limit, Entity-Schatten, Wolken und Biom-Übergang aus, optional Renderdistanz begrenzen. Stellt beim Ausschalten zurück (bei einem Absturz bleiben die Werte in `options.txt`). |

Die Mixins (`SoundManagerMixin`, `ParticleEngineMixin`, `ScreenEffectRendererMixin`, `GuiOverlayMixin`, `ClientPacketListenerMixin`) haben `require = 0`
und sind gegen die echten Namen aufgelöst (Refmap geprüft). Zusammen mit Sodium ungeprüft.

## HUD-Design "Void-Glas"
Alle HUD-Elemente teilen sich einen Stil (`HudStyle`): abgerundete Glas-Karten mit weichem Schatten und Akzentlinie, Leisten mit Nachzieh-Anzeige, kleine Pixel-Symbole und weiche Animationen. Statusfarben zeigen Zustände (FPS, Ping, Haltbarkeit, K/D). Die Farben folgen dem Theme-Preset.

## Vorschau im Spiel
Jedes Modul hat in der Modul-Liste einen Knopf "Test" und in seinen Einstellungen "Vorschau im Spiel". Das Menü schließt sich für ca. 7 Sekunden, das Modul wird bei Bedarf kurz eingeschaltet und mit simulierten Treffern, Kills, Schaden oder Bewegung vorgeführt. Danach ist alles wieder wie vorher. Simulierte Ereignisse zählen nicht in die Statistik und gehen nicht an den Server.

## Noch nicht gebaut (Vorgabe vom Spec)

Eigener Himmel (Sterne, Aurora, schwarzes Loch ...), Block-Umrandung, Verzauberungs-Glanz in Farbe oder Regenbogen, Item-Markierungen,
Death-Item beim Kill, 3D-Textur-Vorschau, UI-Skalierung 80-125 %, Sprachauswahl (en/de), ModMenu-Eintrag, Server-Relay für Umhänge,
Lyrics-HUD, Fullbright über die normale Helligkeit hinaus.
