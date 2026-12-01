// SoulSteal Souls – merkt sich, wer gerade mit dem SoulSteal Client spielt.
// Cloudflare Worker, braucht eine KV-Bindung mit dem Namen SOULS.
//   POST /ping  {"uuid":"..."}  -> Spieler als online markieren, Antwort: {"users":[...]}
//   GET  /users                 -> {"users":[...]}
//   GET  /capes                 -> {"capes":{uuid: version}}   (SoulSteal-Capes aller Spieler)
//   GET  /cape/<uuid>.png       -> Cape-Bild
//   POST /cape   (Mojang-Join-Prüfung, Body = PNG) -> eigenes Cape setzen
//   DELETE /cape (Mojang-Join-Prüfung)             -> eigenes Cape entfernen
const TTL = 30 * 60 * 1000;      // so lange gilt ein Spieler als SoulSteal-Spieler nach dem letzten Ping
const REFRESH = 10 * 60 * 1000;  // erst neu speichern, wenn weniger als 10 Min übrig sind (spart Schreibzugriffe)
const UUID_RE = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/;
const HEADERS = { 'Content-Type': 'application/json', 'Access-Control-Allow-Origin': '*' };
const MAX_CAPE = 400 * 1024;

let capesMem = null, capesAt = 0;
async function capes(env, fresh) {
  if (!fresh && capesMem && Date.now() - capesAt < 20000) return capesMem;
  capesMem = (await env.SOULS.get('capes', 'json')) || {};
  capesAt = Date.now();
  return capesMem;
}
// Wer ist das? Wie bei echten Minecraft-Servern: Der Launcher meldet sich bei Mojang mit einer Zufalls-ID an,
// der Server fragt Mojang "hat sich <Name> mit dieser ID angemeldet?". Das Token geht nie an diesen Server.
const UA = { 'User-Agent': 'SoulSteal-Souls/1.0 (+https://veleyo716-sys.github.io/soulsteal-client)' };
const dash = id => `${id.slice(0, 8)}-${id.slice(8, 12)}-${id.slice(12, 16)}-${id.slice(16, 20)}-${id.slice(20)}`;
async function whoami(req) {
  const name = req.headers.get('X-Soul-Name') || '', sid = req.headers.get('X-Soul-Server') || '';
  if (/^[A-Za-z0-9_]{1,16}$/.test(name) && /^[0-9a-f]{16,64}$/.test(sid)) {
    const r = await fetch(`https://sessionserver.mojang.com/session/minecraft/hasJoined?username=${name}&serverId=${sid}`, { headers: UA });
    console.log('hasJoined', r.status);
    if (r.status === 200) {
      const id = String((await r.json()).id || '').toLowerCase();
      if (/^[0-9a-f]{32}$/.test(id)) return dash(id);
    }
  }
  const auth = req.headers.get('Authorization') || '';
  if (auth.startsWith('Bearer ') && auth.length > 30) {
    const r = await fetch('https://api.minecraftservices.com/minecraft/profile', { headers: { ...UA, Authorization: auth } });
    console.log('profile', r.status);
    if (r.ok) {
      const id = String((await r.json()).id || '').toLowerCase();
      if (/^[0-9a-f]{32}$/.test(id)) return dash(id);
    }
  }
  return null;
}

let mem = null, memAt = 0;
async function load(env, fresh) {
  if (!fresh && mem && Date.now() - memAt < 20000) return mem;
  mem = (await env.SOULS.get('all', 'json')) || {};
  memAt = Date.now();
  return mem;
}
const online = all => { const now = Date.now(); return Object.keys(all).filter(k => all[k] > now); };
const json = (obj, status = 200) => new Response(JSON.stringify(obj), { status, headers: HEADERS });

export default {
  async fetch(req, env) {
    const { pathname } = new URL(req.url);
    if (req.method === 'OPTIONS') return new Response(null, { headers: { ...HEADERS, 'Access-Control-Allow-Methods': 'GET, POST, DELETE', 'Access-Control-Allow-Headers': 'Content-Type, Authorization, X-Soul-Name, X-Soul-Server' } });

    if (pathname === '/ping' && req.method === 'POST') {
      let uuid = '';
      try { uuid = String((await req.json()).uuid || '').toLowerCase(); } catch {}
      if (!UUID_RE.test(uuid)) return json({ error: 'bad uuid' }, 400);
      let all = await load(env);
      const now = Date.now();
      if (!all[uuid] || all[uuid] - now < REFRESH) {
        all = await load(env, true);
        for (const k of Object.keys(all)) if (all[k] <= now) delete all[k];
        all[uuid] = now + TTL;
        await env.SOULS.put('all', JSON.stringify(all));
      }
      return json({ users: online(all) });
    }
    if (pathname === '/users') return json({ users: online(await load(env)) });
    if (pathname === '/capes') return json({ capes: await capes(env) });
    if (pathname === '/diag') {
      const a = await fetch('https://sessionserver.mojang.com/session/minecraft/hasJoined?username=Notch&serverId=0000000000000000', { headers: UA }).then(r => r.status).catch(e => 'err ' + e.message);
      const b = await fetch('https://api.minecraftservices.com/minecraft/profile', { headers: UA }).then(r => r.status).catch(e => 'err ' + e.message);
      return json({ hasJoined: a, profile: b });
    }
    const m = pathname.match(/^\/cape\/([0-9a-f-]{36})\.png$/);
    if (m && req.method === 'GET') {
      const img = await env.SOULS.get('cape:' + m[1], 'arrayBuffer');
      if (!img) return json({ error: 'no cape' }, 404);
      return new Response(img, { headers: { 'Content-Type': 'image/png', 'Cache-Control': 'public, max-age=300', 'Access-Control-Allow-Origin': '*' } });
    }
    if (pathname === '/cape' && (req.method === 'POST' || req.method === 'DELETE')) {
      const uuid = await whoami(req);
      if (!uuid) return json({ error: 'not signed in' }, 401);
      const all = await capes(env, true);
      if (req.method === 'DELETE') {
        delete all[uuid];
        await env.SOULS.delete('cape:' + uuid);
      } else {
        const buf = await req.arrayBuffer();
        const b = new Uint8Array(buf);
        const png = b.length > 8 && b[0] === 0x89 && b[1] === 0x50 && b[2] === 0x4e && b[3] === 0x47;
        if (!png || b.length > MAX_CAPE) return json({ error: 'bad image' }, 400);
        await env.SOULS.put('cape:' + uuid, buf);
        all[uuid] = Date.now();
      }
      await env.SOULS.put('capes', JSON.stringify(all));
      capesMem = all; capesAt = Date.now();
      return json({ ok: true, uuid, version: all[uuid] || 0 });
    }
    return json({ name: 'SoulSteal Souls', online: online(await load(env)).length });
  }
};
