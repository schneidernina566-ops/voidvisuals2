# Testliste

Status je Feature, ehrlich: **✅ umgesetzt**, **◐ Näherung** (macht etwas Ähnliches, nicht exakt das Verlangte),
**❌ nicht umgesetzt** (braucht Mixins oder Shader, die ohne Build nicht sicher geschrieben werden können).

**Wichtig:** Der Build ist grün (alles kompiliert), aber nichts davon wurde im Spiel getestet. Starte mit `./gradlew runClient` und hake ab.
Menü im Spiel: **Rechts-Shift**. Texture-Mixer: **M**. Zoom: **C** (halten).
Beim ersten Start sind nur Texture-Mixer, FPS, Leben/Hunger, Hotbar-Hervorhebung und Schaden-Flash an.

Stand: 46 ✅, 13 ◐, 41 ❌ von 100, plus Features 101-104.

## A) Texture-Mixer (1-15), Menü: Taste M

| Nr | Feature | Status | Test |
|---|---|---|---|
| 1 | Mixer-GUI per Hotkey | ✅ | M drücken, Fenster erscheint (Feature "Texture-Mixer" muss an sein) |
| 2 | Mehrere Packs als Ebenen | ✅ | Pack wählen, "Ebene hinzufügen", zweites Pack ebenso |
| 3 | Deckkraft pro Ebene | ✅ | Regler ziehen, Vorschau ändert sich |
| 4 | Blend-Modi (6) | ✅ | "Modus" durchklicken |
| 5 | Override pro Asset | ✅ | Asset-Pfad eintragen, Ebene wählen, "Override" klicken |
| 6 | Live-Vorschau | ◐ | 2D-Vorschau (nicht 3D drehbar) |
| 7 | Ebenen sortieren | ◐ | per Buttons "hoch/runter", kein Drag&Drop |
| 8 | Masken | ✅ | "Maske" durchklicken (Hälfte, Verlauf, Kanten) |
| 9 | Farbanpassung | ✅ | Hue, Sättigung, Helligkeit, Kontrast |
| 10 | Presets | ✅ | Namen eintippen, "Preset speichern", dann wählen und "Laden" |
| 11 | Export als Pack | ✅ | "Als Pack exportieren", ZIP erscheint in resourcepacks/ |
| 12 | Drag&Drop-Import | ✅ | ZIP oder Ordner ins offene Mixer-Fenster ziehen |
| 13 | Zufalls-Mix | ◐ | funktioniert, Seed wird aber nicht angezeigt (zeitbasiert) |
| 14 | Undo/Redo | ✅ | nach Änderungen "Undo" |
| 15 | Reload ohne Neustart | ✅ | "Anwenden (live)": Mix-Pack wird aktiv, Ressourcen laden neu |

## B) HUD (16-30), Positionen im HUD-Editor (Config-Menü)

| Nr | Feature | Status |
|---|---|---|
| 16 | Hotbar | ◐ leuchtender Rahmen um den gewählten Slot statt eigener Hotbar |
| 17 | Leben/Hunger-Leisten | ✅ |
| 18 | Rüstung mit Haltbarkeit | ✅ |
| 19 | Koordinaten + Biom | ✅ (zwei Elemente) |
| 20 | FPS/Ping | ✅ (zwei Elemente) |
| 21 | Effekt-Panel | ✅ |
| 22 | Keystrokes + CPS | ✅ |
| 23 | Item-Counter | ✅ |
| 24 | Kompass-Leiste | ✅ |
| 25 | Uhrzeit | ✅ |
| 26 | Geschwindigkeit | ✅ |
| 27 | XP-Leiste | ✅ (zusätzlich zur Vanilla-Leiste) |
| 28 | Boss-Bar-Design | ❌ |
| 29 | HUD-Editor | ✅ Ziehen mit der Maus |
| 30 | HUD-Themes | ✅ 5 Presets im Config-Menü |

## C) Kampf (31-40)

31 ✅ Treffer-Partikel · 32 ✅ Schadenszahlen (steigen am Fadenkreuz auf, nicht am Mob) · 33 ✅ Screen-Flash ·
34 ✅ Low-Health-Vignette · 35 ✅ Kill-Burst · 36 ✅ Combo-Zähler · 37 ✅ Crit-Partikel · 38 ❌ Farb-Overlay auf Mobs ·
39 ◐ Swing-Trail als Partikel · 40 ✅ Schadensrichtung

## D) Partikel und Welt (41-55)

41 ✅ Lauf · 42 ✅ Sprung · 43 ✅ Landung · 44 ✅ Blockabbau · 45 ✅ Platzieren · 46 ◐ Splash (Partikel beim Eintauchen) ·
47 ❌ Regen/Schnee · 48 ◐ Fackel-Flammen (nur Fackel in der Hand) · 49 ◐ Schwebe-Partikel (nicht biomabhängig) ·
50 ❌ Sternenhimmel · 51 ❌ Himmelsfarbe · 52 ❌ Sonne/Mond · 53 ❌ Wolken · 54 ❌ Nebel · 55 ❌ Blitz

## E) Items und Rendering (56-70)

56-63 ❌ (Item-Glow, Glint-Farben, Viewmodel, Swing-Animation, Feuer-Overlay, Schild, Umhang) ·
64 ◐ Eigener Nametag als HUD-Element (Regenbogen), **nicht** über dem Kopf · 65-70 ❌

## F) Kamera (71-80)

71 ✅ Zoom mit Easing (C halten) · 72 ❌ Sway · 73 ❌ Cinematic · 74 ✅ FOV-Dynamik · 75 ❌ Third-Person-Abstand ·
76 ✅ Screenshot-Modus (Taste unter Steuerung belegen) · 77 ❌ Shake · 78 ◐ Bobbing nur an/aus · 79 ❌ · 80 ❌

## G) Menüs (81-90)

81-86 ❌ · 87 ✅ Config-Screen mit Suche (Rechts-Shift) · 88 ❌ · 89 ✅ Crosshair-Editor · 90 ❌

## H) Post-Processing und System (91-100)

91 ❌ Bloom · 92 ✅ Vignette · 93 ◐ Farb-Overlay/Helligkeit (keine echte Farbkorrektur) · 94 ❌ · 95 ❌ ·
96 ◐ Filter-Presets (Warm, Kalt, Noir, Retro als Overlay) · 97 ◐ nur Scanlines, kein Pixelate · 98 ✅ Tageszeit-Stimmung ·
99 ❌ Performance-Profile · 100 ✅ Profil-System mit Hotkey (Taste unter Steuerung belegen)

## 101-104: Nametag und Mod-Erkennung

| Nr | Status | Hinweis |
|---|---|---|
| 101 | ◐ | Regenbogen-Name als HUD-Liste, nicht als Nametag über dem Kopf (dafür bräuchte es einen Mixin) |
| 102 | ◐ | Backend ist getestet (10 Tests grün). Die Mojang-Anmeldung im Client (`joinServer`) ist ungeprüft |
| 103 | ✅ | Stil, Farbe, Abzeichen einstellbar, andere Mod-Nutzer sehen sie in der Liste |
| 104 | ✅ | Opt-in (Feature einschalten), Ausschalten löscht Daten, "Unsichtbar"-Option, Rate-Limit, keine IP-Speicherung |

## Auto-Updater
| Teil | Status |
|---|---|
| Versionsvergleich, Release-Suche, Download, Pruefsumme, Austausch (Linux-Helfer) | ✅ Unit-Tests gegen lokalen Server |
| Echter Download von GitHub | ◐ erst moeglich, wenn das Repo oeffentlich ist |
| Windows-Helfer (PowerShell) | ◐ Befehl getestet, nicht ausgefuehrt |
| Knopf im Menue | ◐ kompiliert, im Spiel nicht angesehen |

## Kill-Effekte (neu, im Spiel noch ungeprüft)
- [ ] Gegner töten: Kill-Effekt erscheint am Gegner (nicht vor dir)
- [ ] Muster und Stile im Feature-Menü wechseln, jeweils testen
- [ ] Zwei Kills in unter 4 s: Banner zeigt DOUBLE KILL, Sound wird höher
- [ ] Kill-Flash und Hit-Marker bei Treffer und Kill
- [ ] Kill-Zähler: nach eigenem Tod Serie 0, Kills bleiben
- [ ] Aura nur in 3. Person sichtbar (Einstellung "In 1. Person zeigen" aus)
- [ ] Farbspur beim Rennen, Level-Up-Effekt bei XP-Level, Respawn-Effekt nach Tod
- [ ] Prüfen, ob die Cosmetics-Ebene und der Stern am Nametag nach der Mixin-Änderung (ohne @Shadow) noch erscheinen

## Design und Menü (neu, im Spiel ungeprüft)
- [ ] Rechts-Shift öffnet das Menü mit Einblend-Effekt, Strg+K öffnet die Befehlspalette
- [ ] Tab-Leiste: Module, Cosmetics, Texturen, Presets, Einstellungen wechseln ohne Flackern
- [ ] Hintergründe Nebula, Aurora, Grid, Embers; Animationen aus
- [ ] Presets: speichern, laden, löschen, Export in die Zwischenablage, Import aus der Zwischenablage
- [ ] Knopf-Zustände: Hover, Fokus per Tab-Taste, Schalter AN/AUS

## Kampf-Module (neu, im Spiel ungeprüft)
- [ ] Kill-Effekte Extra: "Vorschau abspielen" für alle 17 Effekte, danach ein echter Kill
- [ ] Hit-Sounds: eingebaute Töne, eigene WAV (config/voidvisuals/sounds/hit.wav), Variation hörbar
- [ ] Schadenszahlen: schwerer Treffer größer und rot; Combo-Zähler zeigt "Beste"
- [ ] PvP-HUD: Farbe gelb bei 1, rot bei 0
- [ ] Totem-Warnung: NO TOTEM erscheint, zwei Pieptöne; Rüstungs-Alarm bei fast kaputter Rüstung
- [ ] Totem-Pop-Zähler: Chat-Zeile bei Pop (eigener und fremder)
- [ ] Gegner-HUD und Kill-Tracker (stats.json wird geschrieben, K/D stimmt nach Tod)
- [ ] CPvP-Klarheit: Totem-/Explosions-Ton stumm, Overlays weg; Partikel-Filter spart FPS
- [ ] Helligkeit und FPS-Boost: an und wieder aus, Werte wie vorher
- [ ] Mit Sodium zusammen starten und alle fünf Mixins prüfen (Log auf Fehler)

## Cosmetics-Erweiterung (neu, im Spiel ungeprüft)
- [ ] Jedes der 29 Stücke anlegen: Sitz, Größe, Schlagrichtung der Flügel
- [ ] Auren Void, Glut, Frost, Nebel
- [ ] Eigener Umhang: Generator-Muster, PNG aus config/voidvisuals/capes/, Umhang weg bei Chestplate?


## Vorschau im Spiel (neu, im Spiel ungeprüft)
- [ ] Modul-Liste: Knopf "Test" neben "Optionen" startet die Vorschau, Menü schließt sich, Hinweisleiste unten mit Fortschritt.
- [ ] Einstellungen eines Moduls: Knopf "Vorschau im Spiel" startet dieselbe Vorschau.
- [ ] Nach 7 Sekunden oder mit Esc öffnet sich das Menü wieder; ein vorher ausgeschaltetes Modul ist wieder aus.
- [ ] Kill-Effekte: drei simulierte Kills (1, 2, 3 in Folge) 4 Blöcke vor dir; Kill-Statistik zählt nicht mit.
- [ ] Treffer-Module (Damage-Zahlen, Combo, Treffer-Partikel, Hit-Sounds): simulierte Treffer.
- [ ] Schaden-Module (Flash, Richtung): simulierter Schaden von hinten.
- [ ] Cosmetics/Aura/Cape: Kamera wechselt in 3. Person und danach zurück.
- [ ] Texturen-Mixer, Auto-Update und Menü-Look: Hinweis "Keine Vorschau".
- [ ] Ohne Welt (Hauptmenü): Hinweis "Die Vorschau geht nur in einer Welt".

## HUD-Design "Void-Glas" (neu, im Spiel ungeprüft)
- [ ] Alle HUD-Elemente haben abgerundete Glas-Karten mit Akzentlinie oben; Farben folgen dem gewählten Theme-Preset.
- [ ] Leben & Hunger: Leiste fällt schnell, blasse Nachzieh-Anzeige folgt langsam; unter 30 % Leben pulsiert die Leiste; Absorption als gelbe Linie, Sättigung als helle Linie.
- [ ] Rüstung: Haltbarkeitsbalken grün/gelb/rot mit Prozent, leere Slots als schwacher Rahmen, unter 15 % blinkt der Balken.
- [ ] Effekt-Panel: Farbpunkt, Name mit römischer Stufe, Restzeit, Fortschrittslinie; unter 10 s blinkt die Zeit rot.
- [ ] Keystrokes: Tasten leuchten weich auf und aus, Leertaste als Strich, L/R mit CPS.
- [ ] Hotbar-Hervorhebung gleitet beim Slot-Wechsel; Kompass blendet zum Rand aus; XP-Leiste mit Stern und Level.
- [ ] FPS und Ping: Symbol färbt sich grün/gelb/rot; Ping-Balken leuchten je nach Qualität.
- [ ] Gegner-HUD mit Rüstungswert, Herz und Nachzieh-Leiste; Kill-Tracker mit K/D-Farbe und drei Kennzahlen.
- [ ] PvP-HUD: leere Vorräte abgedunkelt; Totem-Zähler mit Totem-Symbol; NO TOTEM und Rüstungs-Alarm als Karten.
- [ ] Combo-Zähler als Karte mit Restzeit-Balken, Kill-Banner mit Schein und Opfer-Karte, HUD-Editor mit Raster.
- [ ] Alles liest sich bei GUI-Skalierung 2, 3 und 4 sauber, nichts überlappt.
