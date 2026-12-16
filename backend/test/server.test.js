'use strict';
const test = require('node:test');
const assert = require('node:assert/strict');
const { createApp, sanitizeStyle, normalizeUuid } = require('../server');

const UUID = '069a79f444e94726a5befca90e38aaf5';
const OTHER = '853c80ef3c3749fdaa49938b674adae6';

async function start(opts = {}) {
  const app = createApp(opts);
  await new Promise((r) => app.server.listen(0, '127.0.0.1', r));
  const base = 'http://127.0.0.1:' + app.server.address().port;
  const call = async (method, path, body, token) => {
    const res = await fetch(base + path, {
      method,
      headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: 'Bearer ' + token } : {}) },
      body: body ? JSON.stringify(body) : undefined,
    });
    const text = await res.text();
    return { status: res.status, json: text ? JSON.parse(text) : null };
  };
  return { app, call, close: () => app.server.close() };
}

test('normalizeUuid akzeptiert Bindestriche und lehnt Muell ab', () => {
  assert.equal(normalizeUuid('069a79f4-44e9-4726-a5be-fca90e38aaf5'), UUID);
  assert.equal(normalizeUuid('nope'), null);
  assert.equal(normalizeUuid(42), null);
});

test('sanitizeStyle ersetzt ungueltige Werte durch Standardwerte', () => {
  const s = sanitizeStyle({ nametag: 'evil', badge: '<script>', color: 'red' });
  assert.deepEqual(s, { nametag: 'rainbow', badge: 'void', color: '#FFFFFF', cosmetics: {} });
  assert.equal(sanitizeStyle({ nametag: 'glow', color: '#00FF00' }).nametag, 'glow');
});

test('Registrierung mit verifizierter UUID klappt, Spieler ist danach sichtbar', async () => {
  const t = await start({ verifyJoin: async () => UUID });
  const { json: ch } = await t.call('POST', '/v1/challenge');
  const reg = await t.call('POST', '/v1/register', { uuid: UUID, name: 'Notch', serverId: ch.serverId, version: '0.1.0' });
  assert.equal(reg.status, 200);
  assert.ok(reg.json.token);
  const users = await t.call('GET', '/v1/users?uuids=' + UUID + ',' + OTHER);
  assert.deepEqual(users.json.users.map((u) => u.uuid), [UUID]);
  t.close();
});

test('Gefaelschte UUID wird abgelehnt (Mojang liefert andere UUID)', async () => {
  const t = await start({ verifyJoin: async () => OTHER });
  const { json: ch } = await t.call('POST', '/v1/challenge');
  const reg = await t.call('POST', '/v1/register', { uuid: UUID, name: 'Notch', serverId: ch.serverId });
  assert.equal(reg.status, 401);
  assert.equal(reg.json.error, 'not_verified');
  t.close();
});

test('Nicht verifizierter Beitritt (Mojang liefert null) wird abgelehnt', async () => {
  const t = await start({ verifyJoin: async () => null });
  const { json: ch } = await t.call('POST', '/v1/challenge');
  const reg = await t.call('POST', '/v1/register', { uuid: UUID, name: 'Notch', serverId: ch.serverId });
  assert.equal(reg.status, 401);
  t.close();
});

test('Challenge gilt nur einmal und unbekannte Challenges scheitern', async () => {
  const t = await start({ verifyJoin: async () => UUID });
  const { json: ch } = await t.call('POST', '/v1/challenge');
  const first = await t.call('POST', '/v1/register', { uuid: UUID, name: 'Notch', serverId: ch.serverId });
  const second = await t.call('POST', '/v1/register', { uuid: UUID, name: 'Notch', serverId: ch.serverId });
  assert.equal(first.status, 200);
  assert.equal(second.status, 401);
  const bogus = await t.call('POST', '/v1/register', { uuid: UUID, name: 'Notch', serverId: 'deadbeef' });
  assert.equal(bogus.status, 401);
  t.close();
});

test('Ungueltige Eingaben liefern 400', async () => {
  const t = await start({ verifyJoin: async () => UUID });
  const { json: ch } = await t.call('POST', '/v1/challenge');
  const bad = await t.call('POST', '/v1/register', { uuid: 'x', name: 'N!', serverId: ch.serverId });
  assert.equal(bad.status, 400);
  t.close();
});

test('Heartbeat, Stil-Update und Loeschen brauchen ein gueltiges Token', async () => {
  const t = await start({ verifyJoin: async () => UUID });
  const { json: ch } = await t.call('POST', '/v1/challenge');
  const { json: reg } = await t.call('POST', '/v1/register', { uuid: UUID, name: 'Notch', serverId: ch.serverId });
  assert.equal((await t.call('POST', '/v1/heartbeat')).status, 401);
  assert.equal((await t.call('POST', '/v1/heartbeat', null, reg.token)).status, 200);
  await t.call('POST', '/v1/style', { style: { nametag: 'glow', badge: 'crown', color: '#112233' } }, reg.token);
  const users = await t.call('GET', '/v1/users?uuids=' + UUID);
  assert.equal(users.json.users[0].style.nametag, 'glow');
  assert.equal((await t.call('DELETE', '/v1/me', null, reg.token)).status, 200);
  const after = await t.call('GET', '/v1/users?uuids=' + UUID);
  assert.equal(after.json.users.length, 0);
  t.close();
});

test('Cosmetics werden gespeichert und ungueltige Werte verworfen', async () => {
  const t = await start({ verifyJoin: async () => UUID });
  const { json: ch } = await t.call('POST', '/v1/challenge');
  const { json: reg } = await t.call('POST', '/v1/register', { uuid: UUID, name: 'Notch', serverId: ch.serverId });
  await t.call('POST', '/v1/style', {
    style: { nametag: 'glow', badge: 'void', color: '#112233',
      cosmetics: { wings: 'angel_wings', head: 'Halo<script>', face: 5, back: 'jetpack', evil: 'x' } },
  }, reg.token);
  const users = await t.call('GET', '/v1/users?uuids=' + UUID);
  assert.deepEqual(users.json.users[0].style.cosmetics, { wings: 'angel_wings', back: 'jetpack' });
  t.close();
});

test('Eintraege verfallen nach der TTL ohne Heartbeat', async () => {
  let clock = 1_000_000;
  const t = await start({ verifyJoin: async () => UUID, now: () => clock, ttlMs: 1000 });
  const { json: ch } = await t.call('POST', '/v1/challenge');
  await t.call('POST', '/v1/register', { uuid: UUID, name: 'Notch', serverId: ch.serverId });
  clock += 5000;
  const users = await t.call('GET', '/v1/users?uuids=' + UUID);
  assert.equal(users.json.users.length, 0);
  t.close();
});

test('Rate-Limit greift', async () => {
  const t = await start({ rateLimit: 3 });
  const codes = [];
  for (let i = 0; i < 6; i++) codes.push((await t.call('GET', '/health')).status);
  assert.ok(codes.includes(429));
  t.close();
});
