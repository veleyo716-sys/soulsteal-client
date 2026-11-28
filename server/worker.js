// SoulSteal Souls – merkt sich, wer gerade mit dem SoulSteal Client spielt.
// Cloudflare Worker, braucht eine KV-Bindung mit dem Namen SOULS.
//   POST /ping  {"uuid":"..."}  -> Spieler als online markieren, Antwort: {"users":[...]}
//   GET  /users                 -> {"users":[...]}
const TTL = 30 * 60 * 1000;      // so lange gilt ein Spieler als SoulSteal-Spieler nach dem letzten Ping
const REFRESH = 10 * 60 * 1000;  // erst neu speichern, wenn weniger als 10 Min übrig sind (spart Schreibzugriffe)
const UUID_RE = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/;
const HEADERS = { 'Content-Type': 'application/json', 'Access-Control-Allow-Origin': '*' };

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
    if (req.method === 'OPTIONS') return new Response(null, { headers: { ...HEADERS, 'Access-Control-Allow-Methods': 'GET, POST', 'Access-Control-Allow-Headers': 'Content-Type' } });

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
    return json({ name: 'SoulSteal Souls', online: online(await load(env)).length });
  }
};
