# Update-Dateien von Void Visuals

Diesen Branch liest die Mod (Minecraft 1.21.11) beim Start. Hier gehört kein Code hinein.

* `update.json`: neueste Version, was sie braucht, Download-Seite und Versionsverlauf.
* `release.json`: Freigabe für das Auto-Update ab Version 2.7.0, mit Prüfsumme und digitaler Unterschrift. Die Mod installiert nur genau diese Datei.
* `registry.json`: Liste der Rollen und Badges für Version 2.3.0 und neuer. Sie kommt aus dem Creator-Werkzeug, sobald KINGPIGGY17 etwas vergibt.
* `badges.json` und `badges.sig`: Liste der offiziellen Badges für Version 2.2.0 mit ihrer digitalen Unterschrift.

Ohne passende Unterschrift ignoriert die Mod diese Dateien. Unterschreiben kann nur KINGPIGGY17 mit seinem privaten Schlüssel. Der Schlüssel
gehört nie in dieses Repo.
