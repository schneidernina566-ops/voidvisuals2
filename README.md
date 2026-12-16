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

## Menue-Design und Tasten

- Das Menue (Rechts-Shift) hat links eine lila Kategorie-Leiste (Alle plus 8 Kategorien mit Anzahl), rechts die Feature-Liste mit Suche.
- Alle Knoepfe sind einheitlich in der Theme-Farbe gehalten (Standard Violett, per Theme-Knopf aenderbar).
- Unten im Menue: **Tasten** oeffnet einen Bildschirm, in dem man alle Mod-Tasten aendert: Knopf anklicken, neue Taste druecken (Esc bricht ab, Entf loescht die Belegung, "Standard" setzt zurueck). Die Belegung steht auch unter Optionen > Steuerung > VoidVisuals und wird in `options.txt` gespeichert.

## Startseite

Rechts-Shift oeffnet jetzt eine Startseite: Spielervorschau links (in einer Welt), Titel mit "Weiter", "Texture-Mixer" und "HUD-Editor" in der Mitte,
rechts Karten (Features, Texturen, Tasten, Look, Update, Hilfe), oben Reiter START/TEXTUREN/EXTRAS, Suche (Enter) und Schneefall im Hintergrund.
"EXTRAS" bzw. die Karte "Features" oeffnet die Kategorie-Liste. Nur kompiliert, im Spiel nicht angesehen.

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

Start > Cosmetics: 18 Stuecke in vier Plaetzen (je eines aktiv), mit Live-Vorschau der Figur.
- **Fluegel:** Engel, Daemon, Schmetterling, Drache, Void (leuchtend, schlagen)
- **Kopf:** Heiligenschein, Krone, Teufelshoerner, Katzenohren, Hasenohren, Weihnachtsmuetze, Zylinder, schwebender Stern
- **Gesicht:** Sonnenbrille, Schnurrbart, Augenklappe
- **Ruecken:** Rucksack, Jetpack

Die Modelle sind aus einfarbigen Quadern gebaut (`CosmeticModels`), gezeichnet von einem Render-Layer (`CosmeticLayer`), der per Mixin am Avatar-Renderer haengt.
Andere Mod-Nutzer sehen deine Auswahl ueber das Backend (Feld `style.cosmetics`, serverseitig gegen eine feste id-Form geprueft, im Client gegen den Katalog).
Nicht im Spiel gesehen: Position, Groesse und die Schlagrichtung der Fluegel sind nach den Modell-Koordinaten gesetzt und muessen im Spiel kontrolliert werden.
Mit Elytra oder Cape ueberlagern sich Fluegel und Rucksack.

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
