90 Module, 234 Cosmetics, Badges, VFX-Studio, Preset-Studio und Performance-Center. Es gibt eine neuere Version: 2.3.0.

## Das brauchst du

| | Version |
| --- | --- |
| Minecraft Java Edition | **1.21.11** (keine andere) |
| Fabric Loader | 0.20.1 oder neuer |
| Fabric API | eine Version für 1.21.11 |
| Java | 21 (bringt der Minecraft-Launcher mit) |

## Installieren

1. Fabric Loader für Minecraft 1.21.11 installieren: https://fabricmc.net/use/installer/
2. `void-visuals-2.2.0.jar` (unten bei „Assets“) und die Fabric API für 1.21.11 in den Ordner `mods` legen.
3. Alle anderen Void-Visuals-Dateien aus `mods` löschen. Zwei Versionen gleichzeitig startet das Spiel nicht.

## Was ist neu

Alle 69 Module und 119 Cosmetics aus 2.1.1 sind noch da. Einstellungen, Outfits und eigene Designs werden übernommen, vorher legt die Mod eine Sicherung an.

### Neu

**Badges**

* Offizielle Badges: Creator, Entwickler, Administrator, Premium, Supporter, Partner, Early Access. Jedes mit eigener Form, Farbe und Animation.
* Das Creator-Badge gehört fest zum Account von KINGPIGGY17. Es gibt keine Einstellung dafür und niemand kann es vergeben.
* Alle anderen offiziellen Badges stehen in einer Liste mit digitaler Unterschrift (Ed25519), die nur KINGPIGGY17 ausstellen kann.
* Eigene Badges mit Name, 9 Symbolen, zwei Farben und Animation, auch für Freunde. Namen offizieller Badges sind gesperrt.
* Badges neben Spielernamen, in der Spielerliste (TAB), im Ziel-HUD, als HUD-Karte und im Cosmetics Studio. Größe und Animation einstellbar.

**HUD 2.0**

* Jedes Element: verschieben, Größe, Deckkraft, Farben, Schrift, Textschatten, Glow, Art und Tempo beim Ein- und Ausblenden.
* 7 Schriften (Uniform, Orbitron, Rajdhani, Exo 2, JetBrains Mono, Quicksand, Audiowide) und eigene `.ttf`-Dateien.
* Ganze HUDs speichern und laden, dazu fünf fertige Vorlagen.
* Neue Anzeigen: Haltbarkeit, Biom, Spielzeit, Server-Info, Netzwerkstatus, Badge.

**VFX-Studio 2.0**

* Lila Aura, Energie-Aura, Blitz-Aura, Schatten-Aura, Regenbogen-Aura, schwebende Partikel, Energie-Ringe, animierte Kreise, Blitz-Spur, Linien-Spur, Portal-Effekte und Treffer-Ringe.
* Jeder Effekt hat Farbe, Farbverlauf, Tempo, Größe, Deckkraft, Intensität, Animation, Schalter, Leistungsmodus und eine Live-Vorschau.

**Cosmetics Studio 2.0**

* 115 neue Cosmetics (jetzt 234): 25 Capes, 20 Hüte, 15 Flügel, 15 Pets, 15 Masken, 15 Trails, 10 Auren. Liste ganz unten.
* Eigene Farbverläufe mit drei Farben, vier Richtungen und Bewegung für alle eingebauten Cosmetics.
* Zehn statt fünf Plätze für Outfits.
* Eigene Capes und Hüte als eine Datei exportieren und bei Freunden importieren.
* Neue Seiten „Neu in 2.2“ und „Badges“.

**Preset-Studio**

* Presets erstellen, umbenennen, duplizieren, löschen, exportieren, importieren und als Text teilen.
* Kategorien PvP, Performance, Minimal, Cinematic, Purple, Competitive und Eigene, für jede eine fertige Vorlage außer „Eigene“.
* Automatisches Speichern. Sicherungen jeden Tag, vor Updates und vor jedem Zurücksetzen, zurückholen mit einem Klick.

**Performance-Center**

* Live-Werte: FPS, Durchschnitt, langsamste 1 %, FPS-Verlauf, Bildzeit, Speicher, Render-Infos, Partikel, Wesen.
* Stufen Low-End, Standard und Hohe Qualität. Grenzen für Partikel, Reichweiten und Animationen, Render-Optimierung, weniger Hintergrund-Effekte.

**Resource-Pack-Mixer 2.0**

* Einzelne Texturen auswählen und vorher ansehen, Reihenfolge ändern, eigene Texturen importieren und exportieren, Auswahlen speichern.
* Zeigt Konflikte, beschädigte Dateien und ob ein Pack zur Version passt.

**Menü 2.0**

* Dashboard, klare Gruppen, größere Karten, neue Symbole, Info-Seite mit Version, Credits und Copyright.

**Benachrichtigungen**

* Für Speichern, Presets, Cosmetics, Module, Fehler und neue Versionen. Jede Art einzeln abschaltbar, dazu Platz, Größe, Dauer und Ton.

**Updates**

* Prüfung auf neue Versionen mit Changelog, Versionsverlauf, Prüfung der Kompatibilität und Sicherung. Es wird nichts von selbst installiert.

### Behoben

* **Tastenanzeige**: Tasten bleiben nicht mehr hängen, erscheinen nie doppelt und folgen sofort jeder Änderung der Belegung. Maustasten, Sondertasten und CPS werden richtig erkannt. Farben, Größe, Rahmen und Hintergrund sind einstellbar.
* **Tastenanzeige**: Die Animation lief erst, nachdem das Menü einmal offen war.
* **Linien**: Alle Linien in der Welt laufen über ein gemeinsames System. Keine falschen Verbindungen mehr, wenn ein Punkt hinter der Kamera liegt, und die richtige Stärke auf 2K- und 4K-Bildschirmen. Dazu Stärke, Deckkraft, Glow, Animation und Reichweite.
* **Speichern**: Dateien werden erst fertig geschrieben und dann getauscht. Ein Absturz beim Speichern zerstört keine Einstellungen mehr.
* **HUD**: Die Tastenanzeige weicht der Infobox links oben aus, statt sie zu überdecken.

### Alle 90 Module

* **PvP (16)**: Combo-Zähler, Reichweite, Ziel-HUD, Schaden, Herz-Warnung, Totem-Pops, Totem-Ringe, Treffer-Effekte, Treffer-Ringe (neu), Pfeil-Spur, Kill-Effekte, Kill-Hologramm, Streitkolben, Trefferfarbe, Hitboxen, Hand & Items
* **HUD (27)**: FPS-Anzeige, CPS-Anzeige, Ping-Anzeige, Biom-Anzeige (neu), Netzwerkstatus (neu), Spielzeit (neu), Server-Info (neu), Server-IP, Koordinaten, Kompass, Uhr, Speicher, Eigener Text, Rüstungs-HUD, Haltbarkeit (neu), Badge-Anzeige (neu), Totem-Zähler, Trank-Status, Schild-Status, Item-Zähler, Tasten, Minimap, Hotbar-Stil, Scoreboard, Fadenkreuz, Streamer-Modus, HUD-Panels
* **Welt (26)**: Tageszeit, Klares Wetter, Fullbright, Kein Nebel, Farbfilter, Himmels-Effekte, Void-Staub, Lauf-Spur, Void-Aura, Lila Aura (neu), Energie-Aura (neu), Blitz-Aura (neu), Schatten-Aura (neu), Regenbogen-Aura (neu), Schwebende Partikel (neu), Energie-Ringe (neu), Animierte Kreise (neu), Blitz-Spur (neu), Linien-Spur (neu), Portal-Effekte (neu), Sprung-Ringe, Abbau-Effekte, Eigener Effekt, TNT-Timer, Block-Umriss, Wegpunkte
* **Items (7)**: Boden-Items, Drop-Partikel, Item-Namen, Item-Marker, Shulker-Inhalt, Item-Schutz, Rüstung ausblenden
* **Werkzeuge (14)**: Menü-Design, Mausspur, Verlassen bestätigen, Neu verbinden, Freelook, Rechner, Presets, Pack-Mixer, HUD verschieben, FPS-Profil, Badges (neu), Linien-System (neu), Benachrichtigungen (neu), Packs neu laden

### Alle 115 neuen Cosmetics

* **Capes (25)**: Sonnenuntergang-Cape, Kirschblüten-Cape, Koi-Cape, Ozean-Cape, Phönix-Cape, Drachenschuppen-Cape, Nachtwald-Cape, Ritter-Cape, Neonstadt-Cape, Frost-Cape, Rosen-Cape, Prisma-Cape, Carbon-Cape, Inferno-Cape, Code-Regen, Tiefsee, Schneefall, Herzschlag, Equalizer, Lavalampe, Plasma, Uhrwerk, Glühwürmchen, Schwarzes Loch, Fallende Blüten
* **Hüte (20)**: Wikingerhelm, Ritterhelm, Piratenhut, Kochmütze, Doktorhut, Propellerkappe, Basecap, Partyhut, Narrenkappe, Leuchtpilz, Frosch-Mütze, Einhorn-Horn, Hirschgeweih, Eiskrone, Flammen-Krone, Kleiner Planet, Kleines UFO, Strohhut, Fuchsohren, Fröhlicher Spross
* **Flügel (15)**: Feen-Flügel, Uhrwerk-Flügel, Frost-Flügel, Blätter-Flügel, Raben-Flügel, Goldene Flügel, Fledermaus-Flügel, Libellen-Flügel, Jet-Flügel, Kirschblüten-Flügel, Knochen-Flügel, Sturm-Flügel, Aurora-Flügel, Pixel-Flügel, Void-Flügel
* **Pets (15)**: Mini-Fuchs, Mini-Pinguin, Mini-Eule, Baby-Schildkröte, Honigbiene, Welpe, Mini-Hase, Qualle, Mini-Roboter, Pilz-Freund, Wolken-Freund, Bonbon-Schnecke, Baby-Einhorn, Baby-Axolotl, Igel
* **Masken (15)**: Drachen-Maske, Wolf-Maske, Kürbis-Maske, Samurai-Maske, Roboter-Maske, Tiki-Maske, Narren-Maske, Panda-Maske, LED-Maske, Kristall-Maske, Taucherbrille, Halbmond-Maske, Void-Maske, Pharao-Maske, Tiger-Maske
* **Trails (15)**: Blasen-Trail, Herbst-Trail, Feder-Trail, Pixel-Trail, Mond-Trail, Kometen-Trail, Runen-Trail, Rauch-Trail, Schmetterlings-Trail, Gold-Trail, Glücks-Trail, Konfetti-Trail, Pfoten-Trail, Galaxie-Trail, Gift-Trail
* **Auren (10)**: Kirschblüten-Aura, Natur-Aura, Wasser-Aura, Heilige Aura, Blutmond-Aura, Musik-Aura, Wind-Aura, Cyber-Aura, Gift-Aura, Planeten-Aura

## Prüfsumme

SHA-256 von `void-visuals-2.2.0.jar`:

    09b1e382680891000addc6e8bab2be1baca760daa71ab73977d23392ab7bee74
