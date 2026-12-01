// SoulSteal Souls – merkt sich, wer gerade mit dem SoulSteal Client spielt.
// Cloudflare Worker, braucht eine KV-Bindung mit dem Namen SOULS.
//   POST /ping  {"uuid":"..."}  -> Spieler als online markieren, Antwort: {"users":[...]}
//   GET  /users                 -> {"users":[...]}
//   GET  /capes                 -> {"capes":{uuid: version}}   (SoulSteal-Capes aller Spieler)
//   GET  /cape/<uuid>.png       -> Cape-Bild
//   POST /cape   (mit Mojang-Zertifikat unterschrieben, Body = PNG) -> eigenes Cape setzen
//   DELETE /cape (mit Mojang-Zertifikat unterschrieben)             -> eigenes Cape entfernen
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
// Wer ist das? Mojang blockt Anfragen von Cloudflare – deshalb prüfen wir offline wie Minecraft beim Chat:
// Der Launcher holt bei Mojang ein Spieler-Zertifikat (von Mojang unterschrieben, enthält deine UUID) und
// unterschreibt damit die Anfrage. Wir prüfen beide Unterschriften mit Mojangs öffentlichen Schlüsseln.
// (Schlüssel von https://api.minecraftservices.com/publickeys → playerCertificateKeys)
const MOJANG_KEYS = [
  'MIICIjANBgkqhkiG9w0BAQEFAAOCAg8AMIICCgKCAgEAylB4B6m5lz7jwrcFz6Fd/fnfUhcvlxsTSn5kIK/2aGG1C3kMy4VjhwlxF6BFUSnfxhNswPjh3ZitkBxEAFY25uzkJFRwHwVA9mdwjashXILtR6OqdLXXFVyUPIURLOSWqGNBtb08EN5fMnG8iFLgEJIBMxs9BvF3s3/FhuHyPKiVTZmXY0WY4ZyYqvoKR+XjaTRPPvBsDa4WI2u1zxXMeHlodT3lnCzVvyOYBLXL6CJgByuOxccJ8hnXfF9yY4F0aeL080Jz/3+EBNG8RO4ByhtBf4Ny8NQ6stWsjfeUIvH7bU/4zCYcYOq4WrInXHqS8qruDmIl7P5XXGcabuzQstPf/h2CRAUpP/PlHXcMlvewjmGU6MfDK+lifScNYwjPxRo4nKTGFZf/0aqHCh/EAsQyLKrOIYRE0lDG3bzBh8ogIMLAugsAfBb6M3mqCqKaTMAf/VAjh5FFJnjS+7bE+bZEV0qwax1CEoPPJL1fIQjOS8zj086gjpGRCtSy9+bTPTfTR/SJ+VUB5G2IeCItkNHpJX2ygojFZ9n5Fnj7R9ZnOM+L8nyIjPu3aePvtcrXlyLhH/hvOfIOjPxOlqW+O5QwSFP4OEcyLAUgDdUgyW36Z5mB285uKW/ighzZsOTevVUG2QwDItObIV6i8RCxFbN2oDHyPaO5j1tTaBNyVt8CAwEAAQ==',
  'MIICIjANBgkqhkiG9w0BAQEFAAOCAg8AMIICCgKCAgEAt4t9NPuu7cktclnaH7eZj0omkLcJHeLz5MKsyJEntHZ0INtuBjSSul3Pp3pBeJN8k3ADdcdBLUN90bcAi7WsQqTx3Ft363q3W7TbM8j2iTEdp/0uVspoRt/DP1tkaWFs/w2WwUv9jbVoBUzfUc4pSTIxRwdjmqjZQfvjwKNDbOx3IhP2H0WXodbISejPi1wBZqNW4m1rnZAXp/EpUguxA8mobCa4vUCBkyFDyXdl69/wUSJHyCPmgcMJ364OlAhIqtwVPShBZObvrK/f0BYk6ShJD3N7TFDatSYsIIdcTKRknaIm91s+EsMrdB9U4Yw+ZJ/pyCB4S3vk8zfDCnb0DWIxYH3/EMzaxl77djmTmMzi/JDITup5z3jfWtRZmrAhU2/+W5IO5hEpo3/bCS9PXIY5xb41Lmp2ZO8dXKtyD66Chchy0W129n8vPl2GIruOdrxsjZAHnneyAb9jm0uaGaphwnEnuecX/qgHY6ZMtayvLLsPst8PO6R1vufMy8WqjK+j7LnC1krL7CPDg0NEhyQTmw5l+NCNjSlvB1juM9V4PARg0bYCOkGXm7ydRCjSSH8CJXZpwnd5cBB5WKAX3KPzutRgMi/LFwNSMZzFuUyXaYOZPpD259yqph1LmGqegEdDriACVU+dVEONFMm8eIuBofe7ljmsAFKW9BINwK0CAwEAAQ=='
];
const b64 = s => Uint8Array.from(atob(s), c => c.charCodeAt(0));
const hex = buf => [...new Uint8Array(buf)].map(x => x.toString(16).padStart(2, '0')).join('');
let mojangKeys = null;
async function whoami(req, body) {
  try {
    const h = k => req.headers.get(k) || '';
    const uuid = h('X-Soul-Uuid').toLowerCase(), expires = Number(h('X-Soul-Expires')), ts = Number(h('X-Soul-Ts'));
    if (!UUID_RE.test(uuid) || !(expires > Date.now()) || !(Math.abs(Date.now() - ts) < 5 * 60 * 1000)) return null;
    const pub = b64(h('X-Soul-Key')), keySig = b64(h('X-Soul-KeySig')), sig = b64(h('X-Soul-Sig'));
    // 1) Hat Mojang diesen Schlüssel für genau diese UUID unterschrieben? (UUID 16 Byte + Ablauf 8 Byte + Schlüssel)
    const payload = new Uint8Array(24 + pub.length);
    const id = uuid.replace(/-/g, '');
    for (let i = 0; i < 16; i++) payload[i] = parseInt(id.substr(i * 2, 2), 16);
    new DataView(payload.buffer).setBigUint64(16, BigInt(expires));
    payload.set(pub, 24);
    mojangKeys ||= await Promise.all(MOJANG_KEYS.map(k => crypto.subtle.importKey('spki', b64(k), { name: 'RSASSA-PKCS1-v1_5', hash: 'SHA-1' }, false, ['verify'])));
    let ok = false;
    for (const k of mojangKeys) if (await crypto.subtle.verify('RSASSA-PKCS1-v1_5', k, keySig, payload)) { ok = true; break; }
    if (!ok) { console.log('mojang sig bad'); return null; }
    // 2) Hat der Spieler mit diesem Schlüssel genau diese Anfrage unterschrieben?
    const pk = await crypto.subtle.importKey('spki', pub, { name: 'RSASSA-PKCS1-v1_5', hash: 'SHA-256' }, false, ['verify']);
    const msg = `soulsteal-cape|${uuid}|${ts}|${req.method}|${hex(await crypto.subtle.digest('SHA-256', body))}`;
    if (!await crypto.subtle.verify('RSASSA-PKCS1-v1_5', pk, sig, new TextEncoder().encode(msg))) { console.log('player sig bad'); return null; }
    return uuid;
  } catch (e) { console.log('verify error', e.message); return null; }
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
    if (req.method === 'OPTIONS') return new Response(null, { headers: { ...HEADERS, 'Access-Control-Allow-Methods': 'GET, POST, DELETE', 'Access-Control-Allow-Headers': 'Content-Type, X-Soul-Uuid, X-Soul-Key, X-Soul-KeySig, X-Soul-Expires, X-Soul-Ts, X-Soul-Sig' } });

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
    const m = pathname.match(/^\/cape\/([0-9a-f-]{36})\.png$/);
    if (m && req.method === 'GET') {
      const img = await env.SOULS.get('cape:' + m[1], 'arrayBuffer');
      if (!img) return json({ error: 'no cape' }, 404);
      return new Response(img, { headers: { 'Content-Type': 'image/png', 'Cache-Control': 'public, max-age=300', 'Access-Control-Allow-Origin': '*' } });
    }
    if (pathname === '/cape' && (req.method === 'POST' || req.method === 'DELETE')) {
      const buf = await req.arrayBuffer();
      if (buf.byteLength > MAX_CAPE) return json({ error: 'bad image' }, 400);
      const uuid = await whoami(req, buf);
      if (!uuid) return json({ error: 'not signed in' }, 401);
      const all = await capes(env, true);
      if (req.method === 'DELETE') {
        delete all[uuid];
        await env.SOULS.delete('cape:' + uuid);
      } else {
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
