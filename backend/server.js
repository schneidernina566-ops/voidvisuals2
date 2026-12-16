'use strict';
/**
 * VoidVisuals Mod-Erkennung (Features 102-104).
 * Keine Abhaengigkeiten, nur Node-Standardbibliothek. Daten liegen nur im Arbeitsspeicher
 * (UUID, Name, Mod-Version, Stil, letzter Heartbeat). IP-Adressen werden nie gespeichert,
 * fuers Rate-Limit gibt es nur gehashte Zaehler mit taeglich wechselndem Salt.
 */
const http = require('node:http');
const https = require('node:https');
const crypto = require('node:crypto');

const UUID_RE = /^[0-9a-f]{32}$/;
const NAME_RE = /^[A-Za-z0-9_]{1,16}$/;
const COLOR_RE = /^#[0-9A-Fa-f]{6}$/;
const NAMETAGS = ['rainbow', 'gradient', 'solid', 'glow'];
const BADGES = ['none', 'void', 'star', 'crown'];
const MAX_BODY = 4096;

function normalizeUuid(raw) {
  if (typeof raw !== 'string') return null;
  const u = raw.replace(/-/g, '').toLowerCase();
  return UUID_RE.test(u) ? u : null;
}

const COSMETIC_SLOTS = ['wings', 'head', 'face', 'back'];
const COSMETIC_ID_RE = /^[a-z_]{1,24}$/;

function sanitizeCosmetics(input) {
  const out = {};
  if (input && typeof input === 'object') {
    for (const slot of COSMETIC_SLOTS) {
      if (typeof input[slot] === 'string' && COSMETIC_ID_RE.test(input[slot])) out[slot] = input[slot];
    }
  }
  return out;
}

function sanitizeStyle(input) {
  const s = input && typeof input === 'object' ? input : {};
  return {
    cosmetics: sanitizeCosmetics(s.cosmetics),
    nametag: NAMETAGS.includes(s.nametag) ? s.nametag : 'rainbow',
    badge: BADGES.includes(s.badge) ? s.badge : 'void',
    color: typeof s.color === 'string' && COLOR_RE.test(s.color) ? s.color : '#FFFFFF',
  };
}

/** Fragt Mojang, ob der Spieler dem serverId beigetreten ist. Gibt die UUID (ohne Bindestriche) oder null zurueck. */
function mojangHasJoined(name, serverId) {
  return new Promise((resolve) => {
    const url = 'https://sessionserver.mojang.com/session/minecraft/hasJoined?username='
      + encodeURIComponent(name) + '&serverId=' + encodeURIComponent(serverId);
    const req = https.get(url, { timeout: 5000 }, (res) => {
      if (res.statusCode !== 200) {
        res.resume();
        resolve(null);
        return;
      }
      let data = '';
      res.on('data', (c) => { data += c; if (data.length > 4096) req.destroy(); });
      res.on('end', () => {
        try {
          resolve(normalizeUuid(JSON.parse(data).id));
        } catch (e) {
          resolve(null);
        }
      });
    });
    req.on('timeout', () => req.destroy());
    req.on('error', () => resolve(null));
  });
}

function createApp(options = {}) {
  const verifyJoin = options.verifyJoin || mojangHasJoined;
  const now = options.now || (() => Date.now());
  const ttlMs = options.ttlMs || 3 * 60 * 1000;
  const challengeTtlMs = options.challengeTtlMs || 60 * 1000;
  const rateLimit = options.rateLimit || 120; // Anfragen pro Minute und Client

  const challenges = new Map(); // serverId -> ablaufzeit
  const users = new Map();      // uuid -> { name, version, style, lastSeen, token }
  const tokens = new Map();     // token -> uuid
  const counters = new Map();   // gehashter Client -> { minute, count }
  let salt = crypto.randomBytes(16);
  let saltDay = Math.floor(now() / 86400000);

  function limited(remote) {
    const day = Math.floor(now() / 86400000);
    if (day !== saltDay) { salt = crypto.randomBytes(16); saltDay = day; counters.clear(); }
    const key = crypto.createHash('sha256').update(salt).update(String(remote)).digest('hex');
    const minute = Math.floor(now() / 60000);
    const c = counters.get(key);
    if (!c || c.minute !== minute) { counters.set(key, { minute, count: 1 }); return false; }
    c.count += 1;
    return c.count > rateLimit;
  }

  function cleanup() {
    const t = now();
    for (const [id, exp] of challenges) if (exp < t) challenges.delete(id);
    for (const [uuid, u] of users) {
      if (t - u.lastSeen > ttlMs) { tokens.delete(u.token); users.delete(uuid); }
    }
  }

  function readJson(req) {
    return new Promise((resolve, reject) => {
      let size = 0;
      const chunks = [];
      req.on('data', (c) => {
        size += c.length;
        if (size > MAX_BODY) { reject(Object.assign(new Error('too large'), { status: 413 })); req.destroy(); return; }
        chunks.push(c);
      });
      req.on('end', () => {
        if (!chunks.length) { resolve({}); return; }
        try { resolve(JSON.parse(Buffer.concat(chunks).toString('utf8'))); }
        catch (e) { reject(Object.assign(new Error('bad json'), { status: 400 })); }
      });
      req.on('error', reject);
    });
  }

  function send(res, status, body) {
    const data = body === undefined ? '' : JSON.stringify(body);
    res.writeHead(status, { 'Content-Type': 'application/json; charset=utf-8', 'Cache-Control': 'no-store' });
    res.end(data);
  }

  function authed(req) {
    const h = req.headers.authorization || '';
    const token = h.startsWith('Bearer ') ? h.slice(7) : '';
    const uuid = tokens.get(token);
    return uuid && users.has(uuid) ? uuid : null;
  }

  async function handle(req, res) {
    cleanup();
    if (limited(req.socket.remoteAddress)) return send(res, 429, { error: 'rate_limited' });
    const url = new URL(req.url, 'http://localhost');
    const route = req.method + ' ' + url.pathname;

    if (route === 'GET /health') return send(res, 200, { ok: true });

    if (route === 'POST /v1/challenge') {
      const serverId = crypto.randomBytes(10).toString('hex');
      challenges.set(serverId, now() + challengeTtlMs);
      return send(res, 200, { serverId });
    }

    if (route === 'POST /v1/register') {
      const body = await readJson(req);
      const uuid = normalizeUuid(body.uuid);
      const name = body.name;
      const serverId = body.serverId;
      if (!uuid || typeof name !== 'string' || !NAME_RE.test(name) || typeof serverId !== 'string') {
        return send(res, 400, { error: 'invalid_request' });
      }
      const expires = challenges.get(serverId);
      if (!expires || expires < now()) return send(res, 401, { error: 'unknown_challenge' });
      challenges.delete(serverId); // jede Challenge gilt nur einmal
      const verified = await verifyJoin(name, serverId);
      if (!verified || verified !== uuid) return send(res, 401, { error: 'not_verified' });
      const old = users.get(uuid);
      if (old) tokens.delete(old.token);
      const token = crypto.randomBytes(24).toString('hex');
      users.set(uuid, {
        name,
        version: typeof body.version === 'string' ? body.version.slice(0, 20) : 'unknown',
        style: sanitizeStyle(body.style),
        lastSeen: now(),
        token,
      });
      tokens.set(token, uuid);
      return send(res, 200, { token });
    }

    if (route === 'POST /v1/heartbeat') {
      const uuid = authed(req);
      if (!uuid) return send(res, 401, { error: 'unauthorized' });
      users.get(uuid).lastSeen = now();
      return send(res, 200, { ok: true });
    }

    if (route === 'POST /v1/style') {
      const uuid = authed(req);
      if (!uuid) return send(res, 401, { error: 'unauthorized' });
      const body = await readJson(req);
      users.get(uuid).style = sanitizeStyle(body.style);
      users.get(uuid).lastSeen = now();
      return send(res, 200, { ok: true });
    }

    if (route === 'GET /v1/users') {
      const wanted = (url.searchParams.get('uuids') || '').split(',').map(normalizeUuid).filter(Boolean).slice(0, 50);
      const out = [];
      for (const uuid of wanted) {
        const u = users.get(uuid);
        if (u && now() - u.lastSeen <= ttlMs) out.push({ uuid, name: u.name, style: u.style });
      }
      return send(res, 200, { users: out });
    }

    if (route === 'DELETE /v1/me') {
      const uuid = authed(req);
      if (!uuid) return send(res, 401, { error: 'unauthorized' });
      tokens.delete(users.get(uuid).token);
      users.delete(uuid);
      return send(res, 200, { deleted: true });
    }

    return send(res, 404, { error: 'not_found' });
  }

  const server = http.createServer((req, res) => {
    handle(req, res).catch((err) => {
      const status = err && err.status ? err.status : 500;
      if (!res.headersSent) send(res, status, { error: status === 500 ? 'internal' : err.message });
    });
  });

  return { server, state: { users, tokens, challenges }, cleanup };
}

module.exports = { createApp, sanitizeStyle, normalizeUuid };

if (require.main === module) {
  const port = Number(process.env.PORT || 8080);
  const { server } = createApp();
  server.listen(port, () => console.log('VoidVisuals-Backend laeuft auf Port ' + port));
}
