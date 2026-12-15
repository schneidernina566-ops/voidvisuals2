# VoidVisuals Backend

Opt-in Mod-Erkennung. Nur Node.js, keine Abhängigkeiten.

```bash
npm test                    # 10 Tests (UUID-Prüfung, Rate-Limit, Ablauf, Löschen)
PORT=8080 npm start         # lokal starten
docker build -t voidvisuals-backend . && docker run -p 8080:8080 voidvisuals-backend
```

Hinter einen HTTPS-Reverse-Proxy (z. B. Caddy oder nginx) stellen und die URL im Mod unter
"Mod-Nutzer & Nametag" als Backend-URL eintragen. Die Daten liegen nur im Arbeitsspeicher
(UUID, Name, Mod-Version, Stil, letzter Heartbeat) und verfallen nach 3 Minuten ohne Heartbeat.
IP-Adressen werden nicht gespeichert.

| Route | Zweck |
|---|---|
| `POST /v1/challenge` | liefert eine einmalige serverId |
| `POST /v1/register` | Client hat Mojang `joinServer` gemacht, Backend prüft `hasJoined` und vergibt ein Token |
| `POST /v1/heartbeat`, `POST /v1/style` | Token nötig |
| `GET /v1/users?uuids=a,b` | welche der UUIDs online sind (max. 50) |
| `DELETE /v1/me` | löscht die eigenen Daten |
