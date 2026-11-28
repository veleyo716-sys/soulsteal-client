// SoulSteal Client – lädt Modpack, Java, Fabric und Mods
const fs = require('fs');
const path = require('path');
const crypto = require('crypto');
const { Readable } = require('stream');
const { pipeline } = require('stream/promises');

const UA = 'SoulStealClient/1.0 (github.com/soulsteal-client)';
const MODRINTH = 'https://api.modrinth.com/v2';

// ---------------- Hilfsfunktionen ----------------
async function getJson(url) {
  const res = await fetch(url, { headers: { 'User-Agent': UA } });
  if (!res.ok) throw new Error(`HTTP ${res.status} bei ${url}`);
  return res.json();
}

function sha1(file) {
  return crypto.createHash('sha1').update(fs.readFileSync(file)).digest('hex');
}

async function download(url, dest, expectedSha1) {
  if (fs.existsSync(dest) && (!expectedSha1 || sha1(dest) === expectedSha1)) return false;
  fs.mkdirSync(path.dirname(dest), { recursive: true });
  const res = await fetch(url, { headers: { 'User-Agent': UA } });
  if (!res.ok) throw new Error(`Download fehlgeschlagen (${res.status}): ${url}`);
  const tmp = dest + '.part';
  await pipeline(Readable.fromWeb(res.body), fs.createWriteStream(tmp));
  if (expectedSha1 && sha1(tmp) !== expectedSha1) {
    fs.unlinkSync(tmp);
    throw new Error('Datei beschädigt: ' + path.basename(dest));
  }
  fs.renameSync(tmp, dest);
  return true;
}

// ---------------- Modpack ----------------
async function loadModpack(url, cacheFile, bundledFile) {
  try {
    if (!url || url.includes('DEIN-GITHUB-NAME')) throw new Error('keine URL');
    const res = await fetch(url + (url.includes('?') ? '&' : '?') + 't=' + Date.now(), { headers: { 'User-Agent': UA } });
    if (!res.ok) throw new Error('HTTP ' + res.status);
    const pack = await res.json();
    fs.writeFileSync(cacheFile, JSON.stringify(pack, null, 2));
    return { pack, source: 'online' };
  } catch {
    if (fs.existsSync(cacheFile)) return { pack: JSON.parse(fs.readFileSync(cacheFile, 'utf8')), source: 'cache' };
    return { pack: JSON.parse(fs.readFileSync(bundledFile, 'utf8')), source: 'eingebaut' };
  }
}

function resolveProfile(pack, id) {
  const p = pack.profiles.find(x => x.id === id) || pack.profiles[0];
  if (p.inheritMods) {
    const base = resolveProfile(pack, p.inheritMods);
    return {
      ...p,
      mods: p.mods || base.mods,
      extraMods: p.extraMods || base.extraMods,
      resourcePacks: p.resourcePacks || base.resourcePacks
    };
  }
  return { mods: [], extraMods: [], resourcePacks: [], ...p };
}

// ---------------- Java ----------------
async function javaMajorFor(gameVersion) {
  try {
    const manifest = await getJson('https://piston-meta.mojang.com/mc/game/version_manifest_v2.json');
    const v = manifest.versions.find(x => x.id === gameVersion);
    if (!v) return 21;
    const vj = await getJson(v.url);
    return vj.javaVersion?.majorVersion || 21;
  } catch {
    return 21;
  }
}

function findJavaExe(dir) {
  const exe = process.platform === 'win32' ? 'javaw.exe' : 'java';
  const stack = [dir];
  while (stack.length) {
    const d = stack.pop();
    if (!fs.existsSync(d)) continue;
    for (const e of fs.readdirSync(d, { withFileTypes: true })) {
      const p = path.join(d, e.name);
      if (e.isDirectory()) stack.push(p);
      else if (e.name === exe && path.basename(path.dirname(p)) === 'bin') return p;
    }
  }
  return null;
}

async function ensureJava(dataDir, major, progress) {
  const dir = path.join(dataDir, 'runtime', 'java-' + major);
  const existing = findJavaExe(dir);
  if (existing) return existing;

  progress({ stage: `Lade Java ${major} herunter…`, percent: 5 });
  const os = process.platform === 'win32' ? 'windows' : process.platform === 'darwin' ? 'mac' : 'linux';
  const arch = process.arch === 'arm64' ? 'aarch64' : 'x64';
  const url = `https://api.adoptium.net/v3/binary/latest/${major}/ga/${os}/${arch}/jre/hotspot/normal/eclipse`;
  const archive = path.join(dataDir, 'runtime', `java-${major}${os === 'windows' ? '.zip' : '.tar.gz'}`);
  await download(url, archive);

  progress({ stage: `Entpacke Java ${major}…`, percent: 15 });
  fs.mkdirSync(dir, { recursive: true });
  if (os === 'windows') {
    const AdmZip = require('adm-zip');
    new AdmZip(archive).extractAllTo(dir, true);
  } else {
    require('child_process').execFileSync('tar', ['-xzf', archive, '-C', dir]);
  }
  fs.unlinkSync(archive);
  const exe = findJavaExe(dir);
  if (!exe) throw new Error('Java konnte nicht installiert werden');
  if (os !== 'windows') fs.chmodSync(exe, 0o755);
  return exe;
}

// ---------------- Fabric ----------------
async function ensureFabric(rootDir, gameVersion, loaderVersion) {
  let loader = loaderVersion;
  if (!loader || loader === 'latest') {
    const list = await getJson(`https://meta.fabricmc.net/v2/versions/loader/${gameVersion}`);
    if (!list.length) throw new Error(`Fabric unterstützt ${gameVersion} noch nicht`);
    loader = (list.find(x => x.loader.stable) || list[0]).loader.version;
  }
  const profile = await getJson(`https://meta.fabricmc.net/v2/versions/loader/${gameVersion}/${loader}/profile/json`);
  const dir = path.join(rootDir, 'versions', profile.id);
  fs.mkdirSync(dir, { recursive: true });
  fs.writeFileSync(path.join(dir, profile.id + '.json'), JSON.stringify(profile, null, 2));
  return profile.id;
}

// ---------------- Mods (Modrinth) ----------------
async function modrinthVersion(idOrSlug, gameVersion) {
  const q = `loaders=${encodeURIComponent('["fabric"]')}&game_versions=${encodeURIComponent(JSON.stringify([gameVersion]))}`;
  const list = await getJson(`${MODRINTH}/project/${encodeURIComponent(idOrSlug)}/version?${q}`);
  return list.find(v => v.version_type === 'release') || list[0] || null;
}

async function resolveMods(mods, gameVersion, progress) {
  const result = new Map();   // project_id -> {file, name}
  const missing = [];
  const queue = mods.map(m => ({ key: m.slug, name: m.name || m.slug }));
  const seen = new Set();
  let n = 0;
  while (queue.length) {
    const { key, name } = queue.shift();
    if (seen.has(key)) continue;
    seen.add(key);
    n++;
    progress({ stage: `Suche Mods… (${name})`, percent: 20 + Math.min(20, n) });
    let v;
    try { v = await modrinthVersion(key, gameVersion); } catch { v = null; }
    if (!v) { missing.push(name); continue; }
    if (result.has(v.project_id)) continue;
    seen.add(v.project_id);
    const file = v.files.find(f => f.primary) || v.files[0];
    result.set(v.project_id, { name, url: file.url, filename: file.filename, sha1: file.hashes.sha1 });
    for (const dep of v.dependencies || []) {
      if (dep.dependency_type === 'required' && dep.project_id && !seen.has(dep.project_id)) {
        queue.push({ key: dep.project_id, name: 'Abhängigkeit von ' + name });
      }
    }
  }
  return { files: [...result.values()], missing };
}

async function syncMods(gameDir, profile, toggles, progress, globalMods = []) {
  const modsDir = path.join(gameDir, 'mods');
  fs.mkdirSync(modsDir, { recursive: true });
  const managedFile = path.join(modsDir, '.soulsteal-managed.json');
  const oldManaged = fs.existsSync(managedFile) ? JSON.parse(fs.readFileSync(managedFile, 'utf8')) : [];

  const enabled = profile.mods.filter(m => m.required || (toggles[m.slug] ?? (m.default !== false)));
  const { files, missing } = await resolveMods(enabled, profile.gameVersion, progress);

  for (const extra of profile.extraMods || []) {
    const on = toggles['extra:' + extra.file] ?? (extra.default !== false);
    if (on && extra.url) files.push({ name: extra.name, url: extra.url, filename: extra.file, sha1: extra.sha1 });
  }

  // SoulSteal-Mods für jedes Profil (z. B. Laterne neben dem Namen). Fehler hier stoppen den Start nie.
  const optional = [];
  for (const g of globalMods || []) {
    if (!g.url || !g.file) continue;
    if (Array.isArray(g.versions) && !g.versions.some(v => profile.gameVersion === v || profile.gameVersion.startsWith(v + '.'))) continue;
    if (toggles['global:' + g.file] === false) continue;
    optional.push({ name: g.name, url: g.url, filename: g.file, sha1: g.sha1 });
  }

  const wanted = new Set([...files, ...optional].map(f => f.filename));
  // Alte, vom Client verwaltete Mods entfernen (eigene Mods des Spielers bleiben!)
  for (const f of oldManaged) {
    if (!wanted.has(f)) { try { fs.unlinkSync(path.join(modsDir, f)); } catch {} }
  }

  let i = 0;
  for (const f of files) {
    i++;
    progress({ stage: `Mods laden ${i}/${files.length}: ${f.name}`, percent: 40 + Math.round((i / files.length) * 40) });
    await download(f.url, path.join(modsDir, f.filename), f.sha1);
  }
  for (const f of optional) {
    try { await download(f.url, path.join(modsDir, f.filename), f.sha1); }
    catch (e) { wanted.delete(f.filename); console.warn('Optionale Mod fehlt:', f.name, e.message); }
  }
  fs.writeFileSync(managedFile, JSON.stringify([...wanted], null, 2));
  return { count: files.length, missing };
}

async function syncResourcePacks(gameDir, profile, progress) {
  const dir = path.join(gameDir, 'resourcepacks');
  fs.mkdirSync(dir, { recursive: true });
  const active = [];
  for (const rp of profile.resourcePacks || []) {
    if (!rp.url) continue;
    progress({ stage: 'Lade Texturepack ' + rp.name, percent: 85 });
    await download(rp.url, path.join(dir, rp.file), rp.sha1);
    active.push('file/' + rp.file);
  }
  // Beim ersten Start die SoulSteal-Packs direkt aktivieren
  const opts = path.join(gameDir, 'options.txt');
  if (active.length && !fs.existsSync(opts)) {
    fs.writeFileSync(opts, `resourcePacks:${JSON.stringify(['vanilla', ...active])}\n`);
  }
}


// ---------------- Mod-Browser (Modrinth) ----------------
async function searchModrinth(query, gameVersion, offset = 0) {
  const facets = JSON.stringify([['categories:fabric'], [`versions:${gameVersion}`], ['project_type:mod']]);
  const url = `${MODRINTH}/search?query=${encodeURIComponent(query || '')}&facets=${encodeURIComponent(facets)}`
    + `&limit=30&offset=${offset}&index=${query ? 'relevance' : 'downloads'}`;
  const r = await getJson(url);
  return {
    total: r.total_hits,
    hits: r.hits.map(h => ({
      id: h.project_id, slug: h.slug, title: h.title, description: h.description,
      icon: h.icon_url, downloads: h.downloads, author: h.author
    }))
  };
}

function readJson(file, fallback) {
  try { return JSON.parse(fs.readFileSync(file, 'utf8')); } catch { return fallback; }
}

function listUserMods(gameDir) {
  return readJson(path.join(gameDir, 'mods', '.soulsteal-user.json'), {});
}

async function installUserMod(gameDir, gameVersion, projectId, title) {
  const modsDir = path.join(gameDir, 'mods');
  fs.mkdirSync(modsDir, { recursive: true });
  const { files } = await resolveMods([{ slug: projectId, name: title }], gameVersion, () => {});
  if (!files.length) throw new Error(`${title} gibt es nicht für ${gameVersion}.`);
  for (const f of files) await download(f.url, path.join(modsDir, f.filename), f.sha1);
  const userFile = path.join(modsDir, '.soulsteal-user.json');
  const user = readJson(userFile, {});
  user[projectId] = { title, files: files.map(f => f.filename) };
  fs.writeFileSync(userFile, JSON.stringify(user, null, 2));
  return { count: files.length };
}

function removeUserMod(gameDir, projectId) {
  const modsDir = path.join(gameDir, 'mods');
  const userFile = path.join(modsDir, '.soulsteal-user.json');
  const user = readJson(userFile, {});
  const entry = user[projectId];
  if (!entry) return;
  delete user[projectId];
  // Dateien behalten, die das Modpack oder eine andere Mod noch braucht
  const keep = new Set(readJson(path.join(modsDir, '.soulsteal-managed.json'), []));
  Object.values(user).forEach(u => u.files.forEach(f => keep.add(f)));
  for (const f of entry.files) {
    if (!keep.has(f)) { try { fs.unlinkSync(path.join(modsDir, f)); } catch {} }
  }
  fs.writeFileSync(userFile, JSON.stringify(user, null, 2));
}

module.exports = { loadModpack, resolveProfile, javaMajorFor, ensureJava, ensureFabric, syncMods, syncResourcePacks,
  searchModrinth, listUserMods, installUserMod, removeUserMod, download, getJson };
