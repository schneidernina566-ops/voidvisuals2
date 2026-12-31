# Void Visuals 2.2.0 (Fabric, Minecraft 1.21.11)

Lila Visual-Client mit 90 Modulen, Cosmetics Studio mit 234 Cosmetics, Badges, HUD-Editor, VFX-Studio, Preset-Studio und Performance-Center.
Erstellt von KINGPIGGY17. Alles passiert nur auf deinem Bildschirm (client-seitig). Alle Änderungen stehen in [CHANGELOG.md](CHANGELOG.md).

## Installieren

1. Fabric Loader 0.20.1 oder neuer für Minecraft 1.21.11 installieren.
2. `void-visuals-2.2.0.jar` und die Fabric API für 1.21.11 in den `mods`-Ordner legen.
3. **Alle alten Void-Visuals-Dateien dort löschen.** Zwei Versionen gleichzeitig startet das Spiel nicht.

Deine Einstellungen, Cosmetics und Outfits bleiben. Vor der ersten Änderung legt die Mod eine Sicherung in `config/voidvisuals/backups` an.

## Bedienen

* **K** öffnet das Menü. **Linksklick** schaltet ein Modul, **Rechtsklick** (oder der Pfeil) öffnet seine Einstellungen. Esc geht zurück.
* **Linke Alt-Taste** halten = Freelook (wenn das Modul an ist).
* Weitere Tasten (Wegpunkt setzen, HUD verschieben, Fullbright) unter Optionen > Steuerung > Void Visuals.
* Die Suche findet auch Einstellungen, auf Deutsch und Englisch. Sprache: Einstellungen > Sprache.

## Menü

* **Dashboard**: Leistung, aktives Preset, dein Badge und die zuletzt verwendeten Module auf einen Blick.
* **PvP, HUD, Welt, Items, Werkzeuge**: alle 90 Module.
* **Studios**: VFX-Studio, Cosmetics Studio, Badges, Design, Hintergrund, Resource-Pack-Mixer.
* **System**: Presets, Performance-Center, Einstellungen, Info (Version, Updates, Credits).

## Badges

* **Offizielle Badges** (Creator, Entwickler, Administrator, Premium, Supporter, Partner, Early Access) vergibt nur KINGPIGGY17. Sie stehen in
  einer Liste mit digitaler Unterschrift (Ed25519). Fehlt die richtige Unterschrift, ignoriert die Mod die Liste.
* Das **Creator-Badge** ist fest an die Account-Nummer (UUID) von KINGPIGGY17 gebunden, nicht an den Namen. Es steht in keiner Einstellung und
  lässt sich nicht vergeben.
* **Eigene Badges** kann jeder gestalten: Name, Symbol, zwei Farben, Animation. Namen wie „Creator“ oder „Admin“ sind dort gesperrt.
* Badges erscheinen neben Namen, in der Spielerliste, im Ziel-HUD und als HUD-Karte. Sehen kann sie nur, wer die Mod hat. Eigene Badges siehst nur du.
* Grenze: Wer die Mod-Datei selbst umbaut, kann auf seinem eigenen Bildschirm alles anzeigen. Bei anderen erscheint davon nichts.

So vergibt KINGPIGGY17 ein Badge: im Spiel unter Badges > Creator-Werkzeuge den Spieler eintragen, dann die Liste unterschreiben und hochladen:

    java tools/badges/BadgeTool.java sign void-visuals-badge-key.txt config/voidvisuals/creator/badges.json

`badges.json` und `badges.sig` gehören danach in den Branch `updates`. Die Schlüsseldatei gehört **nie** in den Quellcode, in eine JAR oder zu anderen Leuten.

## Cosmetics Studio

Klick auf eine Karte = anziehen, Rechtsklick = Optionen, Herz = Favorit. Fährst du mit der Maus über eine Karte, probiert deine Figur sie
rechts an. Die Figur drehst du mit der Maus, das Mausrad zoomt.

* **234 Cosmetics**: 45 Capes (22 animiert), 42 Hüte, 25 Flügel, 12 Rücken-Items, 25 Schulter-Pets, 9 Kopf-Accessoires, 23 Masken,
  8 Bandanas, 25 Trails, 20 Auren. Pro Platz eins, also bis zu zehn gleichzeitig. Die 115 neuen findest du unter **Neu in 2.2**.
* **Optionen je Cosmetic**: Größe, Position, Drehung, Farben (Original, eigene, Theme, Regenbogen, **eigener Farbverlauf** mit drei Farben),
  Deckkraft, Leuchten, Tempo, Effekte. Capes haben dazu Form, Breite, Länge, Weichheit und Wind.
* **Outfits**: zehn Plätze zum Speichern, Umbenennen, Duplizieren, Löschen, Exportieren und Importieren (Text oder Datei).
* **Cosmetic Creator**: Capes malen (Stift, Füllen, Stempel, Muster, Verlauf, bewegtes Licht) und Hüte zusammenbauen.
* **Import**: PNG- und JSON-Dateien auf das Fenster ziehen oder in `config/voidvisuals/import` legen. Capes im Format des Spiels, hochkante
  Bilder, animierte Streifen, Block- und Item-Modelle (Blockbench) und das eigene Format. Fehlerhafte Dateien werden mit Grund abgelehnt.
* **Andere Spieler**: aus, dein Look auf allen oder Outfits für ausgewählte Spieler. Das siehst nur du.

## HUD, Presets und Leistung

* **HUD-Editor**: ziehen = bewegen, Mausrad = Größe, Rechtsklick = Aussehen (Deckkraft, Farben, Schrift, Schatten, Glow, Ein- und Ausblenden).
  Ganze HUDs lassen sich speichern. Eigene Schriften: `.ttf` in `config/voidvisuals/fonts`.
* **Preset-Studio**: erstellen, umbenennen, duplizieren, löschen, teilen (Text oder Datei), automatisch speichern. Fertige Vorlagen für PvP,
  Performance, Minimal, Cinematic, Purple und Competitive.
* **Performance-Center**: misst Bildrate und Bildzeiten, drei Stufen, Grenzen für Partikel und Reichweiten, Render-Optimierung.
* **Sicherungen**: jeden Tag, vor jedem Update und vor jedem Zurücksetzen. Zurückholen im Preset-Studio.

## Module

* **PvP (16)**: Combo-Zähler, Reichweite, Ziel-HUD, Schaden, Herz-Warnung, Totem-Pops, Totem-Ringe, Treffer-Effekte, **Treffer-Ringe**,
  Pfeil-Spur, Kill-Effekte, Kill-Hologramm, Streitkolben, Trefferfarbe, Hitboxen, Hand & Items
* **HUD (27)**: FPS-Anzeige, CPS-Anzeige, Ping-Anzeige, **Biom-Anzeige**, **Netzwerkstatus**, **Spielzeit**, **Server-Info**, Server-IP,
  Koordinaten, Kompass, Uhr, Speicher, Eigener Text, Rüstungs-HUD, **Haltbarkeit**, **Badge-Anzeige**, Totem-Zähler, Trank-Status, Schild-Status, Item-Zähler, Tasten, Minimap, Hotbar-Stil, Scoreboard, Fadenkreuz, Streamer-Modus, HUD-Panels
* **Welt (26)**: Tageszeit, Klares Wetter, Fullbright, Kein Nebel, Farbfilter, Himmels-Effekte, Void-Staub, Lauf-Spur, Void-Aura, **Lila
  Aura**, **Energie-Aura**, **Blitz-Aura**, **Schatten-Aura**, **Regenbogen-Aura**, **Schwebende Partikel**, **Energie-Ringe**, **Animierte
  Kreise**, **Blitz-Spur**, **Linien-Spur**, **Portal-Effekte**, Sprung-Ringe, Abbau-Effekte, Eigener Effekt, TNT-Timer, Block-Umriss,
  Wegpunkte
* **Items (7)**: Boden-Items, Drop-Partikel, Item-Namen, Item-Marker, Shulker-Inhalt, Item-Schutz, Rüstung ausblenden
* **Werkzeuge (14)**: Menü-Design, Mausspur, Verlassen bestätigen, Neu verbinden, Freelook, Rechner, Presets, Pack-Mixer, HUD verschieben,
  FPS-Profil, **Badges**, **Linien-System**, **Benachrichtigungen**, Packs neu laden

**Fett** = neu in 2.2. Manche Server verbieten einzelne Module, zum Beispiel Freelook, Fullbright, Minimap oder Hitboxen. Schau vorher in die Regeln.

## Updates

Die Mod liest beim Start eine öffentliche Datei auf GitHub (Branch `updates` in diesem Repo) und meldet neue Versionen. Sie sendet nichts über
dich und installiert nichts selbst. Abschalten: Info > Updates. Für eine neue Version trägt KINGPIGGY17 sie in `update.json` im Branch `updates` ein.

## Bauen und testen

    ./gradlew build                 Java 21 nötig, Ergebnis: build/libs/void-visuals-2.2.0.jar
    ./gradlew runClientGameTest     startet das echte Spiel, probiert alle Module und Seiten, macht Screenshots
    ./gradlew runReleaseJar         startet die fertige JAR wie ein normaler Launcher
    python3 tools/make_assets.py    zeichnet alle Icons und Partikel neu
    python3 tools/make_badges.py    zeichnet die Badges neu
    python3 tools/cosmetics/build.py          baut alle 143 Cosmetic-Modelle neu (mit -s auch eine Vorschau)
    python3 tools/cosmetics/make_sprites.py   zeichnet Cosmetic-Icons und Effekt-Bilder
    python3 tools/check_lang.py     zeigt Menütexte ohne deutsche Übersetzung

Ohne Bildschirm `xvfb-run -a` davor setzen. Einzelne Testteile: Umgebungsvariable `VV_PART` (v22, world, modules, clicks, menus, cosmetics, server).

## Aufbau

`Modules.java` Liste aller Module mit ihren Optionen · `ui/` Farben, Zeichnen, Schriften, Animationen · `gui/` Menüseiten · `badges/` Badges und
unterschriebene Liste · `cosmetics/` Modelle, Cape-Physik, Auren, Outfits, Import · `hud/` HUD · `vfx/` Partikel, Linien, Vorschau ·
`profiles/` Presets und Sicherungen · `resourcepacks/` Mixer und Prüfung · `features/` Logik der Module · `mixin/` Eingriffe ins Spiel

## Grenzen

* Nicht mit anderen Mods getestet (zum Beispiel Sodium, Iris). Der Test lief ohne echte Grafikkarte, FPS-Werte gibt es deshalb nicht.
* Cosmetics sieht nur, wer die Mod selbst hat, und zwar nur seine eigenen. Damit andere sie sehen, bräuchte es einen Server, der sie verteilt.
* Schadenszahlen und Ziel-HUD zeigen nur, was der Server an Leben mitschickt.
* Preset „Competitive“ lässt Module weg, die Server üblicherweise verbieten. Was erlaubt ist, entscheidet trotzdem der Server.

## Lizenz

© 2026 KINGPIGGY17. Alle Rechte vorbehalten. Spielen und Videos machen ist erlaubt. Verändern, weiterverbreiten, verkaufen oder Teile
übernehmen geht nur mit schriftlicher Erlaubnis von KINGPIGGY17. Nur KINGPIGGY17 darf die Lizenz ändern. Der ganze Text steht in `LICENSE`.

Nicht von KINGPIGGY17: die sechs Schriften Orbitron, Rajdhani, Exo 2, JetBrains Mono, Quicksand und Audiowide. Sie stehen unter der SIL Open
Font License, die Texte liegen in `assets/voidvisuals/font/licenses`. Alle Bilder, Modelle, Badges und Cosmetics sind selbst gemacht.
