# Void Visuals 2.1 (Fabric, Minecraft 1.21.11)

Lila Visual-Client mit 69 Modulen, Cosmetics Studio mit 119 Cosmetics, VFX-Studio, 10 Designs und eigenem Hintergrund-Studio.
Erstellt von KINGPIGGY17. Alles passiert nur auf deinem Bildschirm (client-seitig).

## Installieren

1. Fabric Loader 0.20.1 oder neuer für Minecraft 1.21.11 installieren.
2. `void-visuals-2.1.1.jar` und die Fabric API für 1.21.11 in den `mods`-Ordner legen.
3. Alte Void-Visuals-Versionen dort löschen. Einstellungen aus 1.x und 2.0 werden übernommen. Kommst du von 1.x: Hintergrund-Vorlage und Akzentfarbe wählst du neu.

## Bedienen

* **K** öffnet das Menü. **Linksklick** schaltet ein Modul, **Rechtsklick** (oder der Pfeil) öffnet seine Einstellungen. Esc geht zurück.
* **Linke Alt-Taste** halten = Freelook (wenn das Modul an ist).
* Weitere Tasten (Wegpunkt setzen, HUD verschieben, Fullbright) unter Optionen > Steuerung > Void Visuals.
* Die Suche findet auch Einstellungen, auf Deutsch und Englisch. Sprache: Einstellungen > Sprache.

## Cosmetics Studio

K drücken, dann links auf **Cosmetics Studio**. Klick auf eine Karte = anziehen, Rechtsklick = Optionen, Herz = Favorit. Fährst du mit
der Maus über eine Karte, probiert deine Figur sie rechts an. Die Figur drehst du mit der Maus, das Mausrad zoomt.

* **119 Cosmetics**: 20 Capes (10 animiert), 22 Hüte, 10 Flügel, 12 Rücken-Items, 10 Schulter-Pets, 9 Kopf-Accessoires, 8 Masken,
  8 Bandanas, 10 Spuren, 10 Auren. Pro Platz eins, also bis zu zehn gleichzeitig.
* **Optionen je Cosmetic**: Größe, Position, Drehung, Farben (Original, eigene, Theme, Regenbogen), Deckkraft, Leuchten, Tempo, Effekte.
  Capes haben dazu Form, Breite, Länge, Weichheit und Wind.
* **Outfits**: fünf Plätze zum Speichern, Umbenennen, Duplizieren, Löschen, Exportieren und Importieren (Text oder Datei).
* **Cosmetic Creator**: Capes malen (Stift, Füllen, Stempel, Muster, bewegtes Licht) und Hüte zusammenbauen.
* **Import**: PNG- und JSON-Dateien auf das Fenster ziehen oder in `config/voidvisuals/import` legen. Capes im Format des Spiels, hochkante
  Bilder, animierte Streifen, Block- und Item-Modelle (Blockbench) und das eigene Format. Fehlerhafte Dateien werden mit Grund abgelehnt.
* **Andere Spieler**: aus, dein Look auf allen oder Outfits für ausgewählte Spieler. Das siehst nur du.

Deine Sachen liegen in `config/voidvisuals`: `cosmetics.json` (Look, Outfits, Favoriten), `cosmetics/` (eigene Designs), `outfits/` (Export).

## Module

* **PvP (15)**: Combo, Reichweite, Ziel-HUD, Schadenszahlen, Herz-Warnung, Totem-Pops, Totem-Ringe, Treffer-Effekte, Pfeil-Spur,
  Kill-Effekte, Kill-Hologramm, Streitkolben-Welle, Trefferfarbe, Hitboxen, Hand & Items
* **HUD (21)**: FPS, CPS, Ping, Server-IP, Koordinaten, Kompass, Uhr, Speicher, eigener Text, Rüstung, Totems, Tränke, Schild,
  Item-Zähler, Tasten, Minimap, Hotbar, Scoreboard, Fadenkreuz, Streamer-Modus, HUD-Panels
* **Welt (15)**: Tageszeit, klares Wetter, Fullbright, kein Nebel, Farbfilter, Himmels-Effekte, Void-Staub, Lauf-Spur, Aura,
  Sprung-Ringe, Abbau-Effekte, eigener Effekt, TNT-Timer, Block-Umriss, Wegpunkte
* **Items (7)**: Boden-Items, Drop-Partikel, Item-Namen, Item-Marker, Shulker-Inhalt, Item-Schutz, Rüstung ausblenden
* **Werkzeuge (11)**: Menü-Design, Mausspur, Verlassen bestätigen, neu verbinden, Freelook, Rechner, Presets, Pack-Mixer, HUD-Editor, FPS-Profil, Packs neu laden

Manche Server verbieten einzelne Module, zum Beispiel Freelook, Fullbright, Minimap oder Hitboxen. Schau vorher in die Regeln.

## Bauen und testen

    ./gradlew build                 Java 21 nötig, Ergebnis: build/libs/void-visuals-2.1.1.jar
    ./gradlew runClientGameTest     startet das echte Spiel, probiert alle Module und Seiten, macht Screenshots
    ./gradlew runReleaseJar         startet die fertige JAR wie ein normaler Launcher
    python3 tools/make_assets.py    zeichnet alle Icons und Partikel neu
    python3 tools/cosmetics/build.py          baut alle 78 Cosmetic-Modelle neu (mit -s auch eine Vorschau)
    python3 tools/cosmetics/make_sprites.py   zeichnet Cosmetic-Icons und Effekt-Bilder
    python3 tools/check_lang.py     zeigt Menütexte ohne deutsche Übersetzung

Ohne Bildschirm `xvfb-run -a` davor setzen.

## Aufbau

`Modules.java` Liste aller Module mit ihren Optionen · `ui/` Farben, Zeichnen, Animationen, Hintergrund · `gui/` Menü und Farbwähler ·
`cosmetics/` Modelle, Cape-Physik, Animationen, Auren, Outfits, Import · `hud/` HUD und Editor · `vfx/` Partikel und Vorschau · `features/` Logik der Module · `mixin/` Eingriffe ins Spiel

## Grenzen

* Nicht mit anderen Mods getestet (zum Beispiel Sodium, Iris). Der Test lief ohne echte Grafikkarte, FPS-Werte gibt es deshalb nicht.
* Cosmetics sieht nur, wer die Mod selbst hat, und zwar nur seine eigenen. Damit andere sie sehen, bräuchte es einen Server, der sie verteilt.
* Pack-Mixer: getestet mit kleinen Test-Packs, Gewinner pro Kategorie, nicht pro Datei.
* Schadenszahlen und Ziel-HUD zeigen nur, was der Server an Leben mitschickt.

## Lizenz

© 2026 KINGPIGGY17. Alle Rechte vorbehalten. Spielen und Videos machen ist erlaubt. Verändern, weiterverbreiten, verkaufen oder Teile
übernehmen geht nur mit schriftlicher Erlaubnis von KINGPIGGY17. Nur KINGPIGGY17 darf die Lizenz ändern. Der ganze Text steht in `LICENSE`.
