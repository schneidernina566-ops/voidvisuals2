# Void Visuals 2.8.0 (Fabric, Minecraft 1.21.11)

Lila Visual-Client mit Glas-Menü, 93 Modulen, 18 eigenen Anime Kill-Effekten, Cosmetics Studio mit 244 Cosmetics, eigenem Konto mit Profil und Badges, HUD-Editor, VFX-Studio, Preset-Studio und Performance-Center.
Erstellt von KINGPIGGY17. Alle Effekte laufen auf deinem Computer, und wenn du willst, sehen andere Spieler mit der Mod deinen Look. Alle Änderungen stehen in [CHANGELOG.md](CHANGELOG.md).

![Void Visuals im Spiel](bilder/vorschau.jpg)

**[Alle Bilder ansehen](GALERIE.md)**

## Herunterladen

Alle Versionen sind für **Minecraft 1.21.11 mit Fabric**. Nimm die neueste.

| Version | Inhalt | Download |
| --- | --- | --- |
| **2.8.0** (neueste) | Stern und Cosmetics der anderen auf normalen Servern sehen, ohne etwas einzurichten | [Release v2.8.0](https://github.com/schneidernina566-ops/voidvisuals2/releases/tag/v2.8.0) |
| 2.7.0 | Updates mit einem Klick im Spiel oder immer automatisch | [Release v2.7.0](https://github.com/schneidernina566-ops/voidvisuals2/releases/tag/v2.7.0) |
| 2.6.0 | Goldener Stern für Spieler mit der Mod, Cosmetics der anderen sehen, Premium für die ersten 10 Spieler | [Release v2.6.0](https://github.com/schneidernina566-ops/voidvisuals2/releases/tag/v2.6.0) |
| 2.5.0 | Veröffentlichen mit einem Klick für den Creator, sonst wie 2.4.0 | [Release v2.5.0](https://github.com/schneidernina566-ops/voidvisuals2/releases/tag/v2.5.0) |
| 2.4.0 | 18 Anime Kill-Effekte mit Live-Vorschau, 93 Module, 244 Cosmetics | [Release v2.4.0](https://github.com/schneidernina566-ops/voidvisuals2/releases/tag/v2.4.0) |
| 2.3.0 | Glas-Design, Konto, Rollen, Badges, 92 Module, 244 Cosmetics | [Release v2.3.0](https://github.com/schneidernina566-ops/voidvisuals2/releases/tag/v2.3.0) |
| 2.2.0 | 90 Module, 234 Cosmetics, VFX-Studio, Preset-Studio | [Release v2.2.0](https://github.com/schneidernina566-ops/voidvisuals2/releases/tag/v2.2.0) |
| 2.1.1 | 69 Module, 119 Cosmetics | [Release v2.1.1](https://github.com/schneidernina566-ops/voidvisuals2/releases/tag/v2.1.1) |

## Installieren

| Du brauchst | Version |
| --- | --- |
| Minecraft Java Edition | **1.21.11** (keine andere) |
| Fabric Loader | 0.20.1 oder neuer |
| Fabric API | eine Version für 1.21.11 |
| Java | 21 (bringt der Minecraft-Launcher mit) |

1. Fabric Loader für Minecraft 1.21.11 installieren.
2. `void-visuals-2.8.0.jar` und die Fabric API für 1.21.11 in den `mods`-Ordner legen.
3. **Alle alten Void-Visuals-Dateien dort löschen.** Zwei Versionen gleichzeitig startet das Spiel nicht.

Ab 2.7.0 musst du das nur einmal machen, danach aktualisiert sich die Mod auf Wunsch selbst (siehe [Updates](#updates)).

Deine Einstellungen, Cosmetics und Outfits bleiben. Vor der ersten Änderung legt die Mod eine Sicherung in `config/voidvisuals/backups` an.

## Bedienen

* **K** öffnet das Menü. **Linksklick** schaltet ein Modul, **Rechtsklick** (oder der Pfeil) öffnet seine Einstellungen. Esc geht zurück.
* **Linke Alt-Taste** halten = Freelook (wenn das Modul an ist).
* Weitere Tasten (Wegpunkt setzen, HUD verschieben, Fullbright, Konto, Zoom) unter Optionen > Steuerung > Void Visuals.
* Die Suche findet auch Einstellungen, auf Deutsch und Englisch. Sprache: Einstellungen > Sprache.

## Menü

| | |
| --- | --- |
| ![PvP-Module](bilder/galerie/menue-pvp.jpg)<br>PvP-Module | ![Anime Kill-Effekte](bilder/galerie/menue-anime.jpg)<br>Anime Kill-Effekte |

* **Dashboard**: Leistung, aktives Preset, dein Badge und die zuletzt verwendeten Module auf einen Blick.
* **PvP, HUD, Welt, Items, Werkzeuge**: die Module nach Bereichen.
* **Anime Kill-Effekte**: 18 animierte Szenen mit Live-Vorschau, eigene Kategorie im Menü.
* **Studios**: VFX-Studio, Cosmetics Studio, Badges, Design, Hintergrund, Resource-Pack-Mixer.
* **System**: Konto, Mitspieler, Presets, Performance-Center, Einstellungen, Info (Version, Updates, Credits).

* **Glas-Design**: durchsichtige Flächen, die Welt ist unscharf dahinter zu sehen. Unter Design > Transparenz stellst du Transparenz,
  Unschärfe, Ränder, Leuchten und Tönung ein, nimmst einen fertigen Look oder speicherst eigene. „Nur Symbole“ macht die Seitenleiste schmal.

## Konto

* Beim ersten Start fragt die Mod nach einem Konto. Es ist **freiwillig**: „Ohne Konto weiter“ lässt alles wie bisher.
* Das Konto liegt nur auf deinem Computer (`config/voidvisuals/accounts`). Es wird nirgends hochgeladen.
* Dein Passwort wird nie gespeichert, nur ein Argon2id-Hash davon. Beim Erstellen bekommst du **einmal** einen Wiederherstellungscode. Schreib
  ihn auf, ohne ihn kann dir niemand ein vergessenes Passwort zurücksetzen.
* Profil: Bild (Skin, eigenes Bild oder Vorlage), Rahmen, zwei Farben, Beschreibung und welche Badges zu sehen sind.
* Sicherheit: Passwort ändern, neuer Wiederherstellungscode, andere Sitzungen beenden, letzte Ereignisse, Konto löschen.
* **Meldungen**: Fehler oder schlechte Inhalte melden. Die Mod macht daraus einen Text, den du dem Team schickst.

### Mitspieler

* Ein **goldener Stern** in der Spielerliste (TAB) und neben dem Namen zeigt, wer auch mit Void Visuals spielt. Du siehst die Cosmetics dieser
  Spieler und sie sehen deine.
* Das geht auf den meisten Servern **ohne Plugin und ohne etwas einzurichten**. Die Mod versteckt deinen Look in der Chat-Kennung, die Minecraft
  beim Verbinden sowieso verschickt und die der Server an alle weitergibt. Ein grüner Punkt auf der Seite **Mitspieler** zeigt, ob der Server mitmacht.
* Die Mod fragt vorher **einmal um Erlaubnis**. Ohne dein Ja wird nichts gesendet. Eigene Designs mit deinen Bildern werden nie verschickt.
* Auf diesem Weg sehen andere die Standardfarben, und einen neuen Look erst nach dem nächsten Beitreten.
* Manche Server geben die Kennung nicht weiter. Dort hilft das Plugin von Void Visuals (dann siehst du auch die Anime Kill-Effekte der anderen) oder
  der Online-Dienst von KINGPIGGY17, falls er einen betreibt. An den Online-Dienst gehen dann auch Spielername und Konto-ID, er sieht deine
  Internet-Adresse und vergisst dich kurz nach dem Verlassen.
* Auf der Seite **Mitspieler** blendest du einzelne Spieler aus oder schaltest alles ab.
* **Die ersten 10 Spieler** können sich dort einen Platz für Premium für immer holen. Es gilt, sobald KINGPIGGY17 es bestätigt hat.

### Rollen

| Rolle | Was sie bekommt |
| --- | --- |
| Nutzer | alles aus den bisherigen Versionen |
| Early Access | Testmodule (Zoom, Chat-Uhrzeit), Test-Cosmetics, Beta-Änderungen |
| Premium | 5 Premium-Cosmetics, 3 HUD-Themes, 3 Effekt-Presets, 2 Profilrahmen, 20 statt 10 Outfit-Plätze |
| Partner | 3 Partner-Cosmetics, Effekt-Preset, 2 Presets für Aufnahmen, 2 Profilrahmen |
| Moderator | Meldungen bearbeiten, geteilte Designs sperren |
| Entwickler | Debug-Konsole, Modul-, Effekt- und HUD-Test, Diagnose, Fehlerberichte |
| Admin | Nutzer verwalten, normale Rollen und Badges vergeben |
| Owner | nur KINGPIGGY17 |

Rollen kommen aus Dateien mit digitaler Unterschrift (Ed25519) von KINGPIGGY17. Eine veränderte, abgelaufene oder fremde Datei wird
abgelehnt. Man kann sich eine Rolle auch nicht geben, indem man Dateien im `config`-Ordner ändert.

## Badges

* **Offizielle Badges** (Void Creator, Entwickler, Administrator, Moderator, Premium, Supporter, Partner, Early Access, Verifiziert) vergibt nur
  das Team. Sie sind unterschrieben. Fehlt die richtige Unterschrift, zeigt die Mod sie nicht.
* Das **Creator-Badge** ist fest an die Account-Nummer (UUID) von KINGPIGGY17 gebunden, nicht an den Namen. Es steht in keiner Einstellung und
  lässt sich nicht vergeben.
* **Eigene Badges** kann jeder gestalten: Name, Symbol, zwei Farben, Animation. Namen wie „Creator“ oder „Admin“ sind dort gesperrt.
* Badges erscheinen neben Namen, in der Spielerliste, im Ziel-HUD und als HUD-Karte. Sehen kann sie nur, wer die Mod hat. Eigene Badges siehst nur du.
* Grenze: Wer die Mod-Datei selbst umbaut, kann auf seinem eigenen Bildschirm alles anzeigen. Bei anderen erscheint davon nichts.

## Cosmetics Studio

| | |
| --- | --- |
| ![Galaxieflügel und Zaubererhut](bilder/galerie/cosmetics-galaxie.jpg)<br>Galaxieflügel und Zaubererhut | ![Kristallflügel und Galaxie-Krone](bilder/galerie/cosmetics-kristall.jpg)<br>Kristallflügel und Galaxie-Krone |
| ![Void-Cape und Mini-Drache](bilder/galerie/cosmetics-void-hinten.jpg)<br>Void-Cape und Mini-Drache | ![Cosmetics Studio](bilder/galerie/menue-cosmetics.jpg)<br>Cosmetics Studio |

Klick auf eine Karte = anziehen, Rechtsklick = Optionen, Herz = Favorit. Fährst du mit der Maus über eine Karte, probiert deine Figur sie
rechts an. Die Figur drehst du mit der Maus, das Mausrad zoomt.

* **244 Cosmetics**: 51 Capes (28 animiert), 42 Hüte, 25 Flügel, 12 Rücken-Items, 25 Schulter-Pets, 9 Kopf-Accessoires, 23 Masken,
  8 Bandanas, 28 Trails, 21 Auren. Pro Platz eins, also bis zu zehn gleichzeitig. 234 sind für alle, 10 gehören zu Premium, Partner und Early
  Access.
* **Optionen je Cosmetic**: Größe, Position, Drehung, Farben (Original, eigene, Theme, Regenbogen, **eigener Farbverlauf** mit drei Farben),
  Deckkraft, Leuchten, Tempo, Effekte. Capes haben dazu Form, Breite, Länge, Weichheit und Wind.
* **Outfits**: zehn Plätze (Premium: zwanzig) zum Speichern, Umbenennen, Duplizieren, Löschen, Exportieren und Importieren (Text oder Datei).
* **Cosmetic Creator**: Capes malen (Stift, Füllen, Stempel, Muster, Verlauf, bewegtes Licht) und Hüte zusammenbauen.
* **Import**: PNG- und JSON-Dateien auf das Fenster ziehen oder in `config/voidvisuals/import` legen. Capes im Format des Spiels, hochkante
  Bilder, animierte Streifen, Block- und Item-Modelle (Blockbench) und das eigene Format. Fehlerhafte Dateien werden mit Grund abgelehnt.
* **Andere Spieler**: aus, dein Look auf allen oder Outfits für ausgewählte Spieler. Das siehst nur du.

## Anime Kill-Effekte

| | |
| --- | --- |
| ![Lunaria, Hüterin der Falter](bilder/galerie/kill-lunaria.jpg)<br>Lunaria, Hüterin der Falter | ![Void-Stern](bilder/galerie/kill-void-stern.jpg)<br>Void-Stern |
| ![Sonnenlotus](bilder/galerie/kill-sonnenlotus.jpg)<br>Sonnenlotus | ![Nebeldrache](bilder/galerie/kill-nebeldrache.jpg)<br>Nebeldrache |

[Alle 18 auf einem Bild](bilder/anime-kill-effekte.jpg)

Besiegst du einen Spieler, spielt an der Stelle eine animierte Szene. Am Anfang ist nur **Lunaria, Hüterin der Falter** an.

| Seltenheit | Effekte |
| --- | --- |
| Exklusiv | Void-Stern |
| Legendär | **Lunaria, Hüterin der Falter**, Nebeldrache, Sternenfall |
| Mythisch | Sonnenlotus, Kristallgarten, Sturmkrone, Tuschekreis |
| Episch | Quallenmeer, Blütensturm, Laternennacht, Winterschwingen, Comic-Knall |
| Selten | Papierkraniche, Pixelzerfall, Klangwelle |
| Gewöhnlich | Runenkreis, Funkenkranz |

* Jede Karte zeigt eine Live-Vorschau. Schalter = an oder aus, Herz = Favorit, Klick = große Vorschau und Einstellungen.
* Suche und Filter nach Seltenheit, Motiv, Favoriten und eingeschalteten Effekten. „In der Welt zeigen“ spielt den Effekt vor dir ab.
* Je Effekt: Größe, Tempo, Partikeldichte, Glow, Deckkraft und eigene Farbe.
* Für alle: zufällig oder der Reihe nach, nur Spieler oder auch Mobs, Umgebung abdunkeln, Zahl gleichzeitig (1 bis 6), Sichtweite, freie Sicht im
  Nahkampf und Mindest-Bildrate. Darunter pausieren sie und der normale Kill-Effekt spielt.
* Die Seltenheit ist nur eine Einordnung, alle 18 sind für alle frei. Es sind keine Wesen im Spiel, sehen kannst nur du sie.
* Figur, Szenen und Bilder sind eigene Entwürfe von Void Visuals und stammen aus keiner Serie.

## HUD, Presets und Leistung

| | |
| --- | --- |
| ![HUD im Kampf](bilder/galerie/hud.jpg)<br>HUD im Kampf | ![HUD-Editor](bilder/galerie/hud-editor.jpg)<br>HUD-Editor |

* **HUD-Editor**: ziehen = bewegen, Mausrad = Größe, Rechtsklick = Aussehen (Deckkraft, Farben, Schrift, Schatten, Glow, Ein- und Ausblenden).
  Ganze HUDs lassen sich speichern. Eigene Schriften: `.ttf` in `config/voidvisuals/fonts`.
* **Preset-Studio**: erstellen, umbenennen, duplizieren, löschen, teilen (Text oder Datei), automatisch speichern. Fertige Vorlagen für PvP,
  Performance, Minimal, Cinematic, Purple und Competitive.
* **Performance-Center**: misst Bildrate und Bildzeiten, drei Stufen, Grenzen für Partikel und Reichweiten, Render-Optimierung.
* **Sicherungen**: jeden Tag, vor jedem Update und vor jedem Zurücksetzen. Zurückholen im Preset-Studio.

## Module

* **PvP (16)**: Combo-Zähler, Reichweite, Ziel-HUD, Schaden, Herz-Warnung, Totem-Pops, Totem-Ringe, Treffer-Effekte, Treffer-Ringe,
  Pfeil-Spur, Kill-Effekte, Kill-Hologramm, Streitkolben, Trefferfarbe, Hitboxen, Hand & Items
* **HUD (27)**: FPS-Anzeige, CPS-Anzeige, Ping-Anzeige, Biom-Anzeige, Netzwerkstatus, Spielzeit, Server-Info, Server-IP,
  Koordinaten, Kompass, Uhr, Speicher, Eigener Text, Rüstungs-HUD, Haltbarkeit, Badge-Anzeige, Totem-Zähler, Trank-Status, Schild-Status, Item-Zähler, Tasten, Minimap, Hotbar-Stil, Scoreboard, Fadenkreuz, Streamer-Modus, HUD-Panels
* **Welt (26)**: Tageszeit, Klares Wetter, Fullbright, Kein Nebel, Farbfilter, Himmels-Effekte, Void-Staub, Lauf-Spur, Void-Aura, Lila
  Aura, Energie-Aura, Blitz-Aura, Schatten-Aura, Regenbogen-Aura, Schwebende Partikel, Energie-Ringe, Animierte
  Kreise, Blitz-Spur, Linien-Spur, Portal-Effekte, Sprung-Ringe, Abbau-Effekte, Eigener Effekt, TNT-Timer, Block-Umriss,
  Wegpunkte
* **Items (7)**: Boden-Items, Drop-Partikel, Item-Namen, Item-Marker, Shulker-Inhalt, Item-Schutz, Rüstung ausblenden
* **Werkzeuge (16)**: Menü-Design, Mausspur, Verlassen bestätigen, Neu verbinden, Freelook, Rechner, Presets, Pack-Mixer, HUD verschieben,
  FPS-Profil, Badges, Linien-System, Benachrichtigungen, Packs neu laden, **Zoom** (Test), **Chat-Uhrzeit** (Test)
* **Anime Kill-Effekte (1)**: ein Modul mit 18 Effekten auf eigener Seite

**Fett** = mit Early Access. Manche Server verbieten einzelne Module, zum Beispiel Freelook, Fullbright, Minimap oder Hitboxen. Schau vorher in die Regeln.

## Updates

Gibt es eine neue Version, zeigt das Dashboard eine Karte mit zwei Knöpfen:

* **Jetzt aktualisieren**: Die Mod lädt die neue Version im Hintergrund und installiert sie, wenn du das Spiel schließt.
* **Immer automatisch**: ab dann passiert das von selbst. Abschalten geht unter Info > Updates.

Installiert wird nur, was KINGPIGGY17 digital unterschrieben hat. Die vorige Version bleibt in `config/voidvisuals/update/old`. Das geht ab
Version 2.7.0 und nur, wenn die Mod im normalen `mods`-Ordner liegt.

Für die Suche liest die Mod beim Start öffentliche Dateien auf GitHub (Branch `updates` in diesem Repo): neue Versionen, Rollen und Badges. Auch
das kannst du unter Info > Updates abschalten. Über dich sendet sie nur etwas, wenn du bei „Mitspieler“ zugestimmt hast.

## Grenzen

* Alles läuft auf deinem Computer. Wer die Mod-Datei selbst umbaut, kann auf seinem eigenen Bildschirm alles freischalten. Rollen oder Badges
  für andere kann er trotzdem nicht ausstellen, dafür fehlt ihm der Schlüssel.
* Nicht mit anderen Mods getestet (zum Beispiel Sodium, Iris). Der Test lief ohne echte Grafikkarte, FPS-Werte gibt es deshalb nicht.
* Cosmetics und Sterne sieht nur, wer die Mod selbst hat. Beide Spieler müssen „Meinen Look anderen zeigen“ eingeschaltet haben.
* Schadenszahlen und Ziel-HUD zeigen nur, was der Server an Leben mitschickt.
* Preset „Competitive“ lässt Module weg, die Server üblicherweise verbieten. Was erlaubt ist, entscheidet trotzdem der Server.

## Lizenz

© 2026 KINGPIGGY17. Alle Rechte vorbehalten. Spielen und Videos machen ist erlaubt. Verändern, weiterverbreiten, verkaufen oder Teile
übernehmen geht nur mit schriftlicher Erlaubnis von KINGPIGGY17. Nur KINGPIGGY17 darf die Lizenz ändern. Der ganze Text steht in `LICENSE`.

Nicht von KINGPIGGY17: die sechs Schriften Orbitron, Rajdhani, Exo 2, JetBrains Mono, Quicksand und Audiowide. Sie stehen unter der SIL Open
Font License, die Texte liegen in `assets/voidvisuals/font/licenses`. Alle Bilder, Modelle, Badges und Cosmetics sind selbst gemacht.
