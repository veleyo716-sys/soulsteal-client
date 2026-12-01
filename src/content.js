// SoulSteal Client – Inhalte (Modpacks, Texturepacks, Shader, Welten, Screenshots)
const fs = require('fs');
const path = require('path');
const { nativeImage } = require('electron');
const { download, getJson } = require('./installer');
const AdmZip = require('adm-zip');

const MODRINTH = 'https://api.modrinth.com/v2';
const TYPES = {
  mod: { folder: 'mods', facet: ['categories:fabric'], loaders: ['fabric'] },
  resourcepack: { folder: 'resourcepacks', loaders: ['minecraft'] },
  shader: { folder: 'shaderpacks', facet: ['categories:iris'], loaders: ['iris'] },
  modpack: { facet: ['categories:fabric'] }
};

function readJson(file, fb) { try { return JSON.parse(fs.readFileSync(file, 'utf8')); } catch { return fb; } }
const inside = (base, p) => { const r = path.resolve(base, p); return r.startsWith(path.resolve(base) + path.sep) ? r : null; };

// ---------- Suche ----------
async function search(type, query, gameVersion, offset = 0) {
  const t = TYPES[type];
  if (!t) throw new Error('Unbekannter Typ');
  const facets = [[`project_type:${type}`]];
  if (t.facet) facets.push(t.facet);
  if (gameVersion && type !== 'modpack') facets.push([`versions:${gameVersion}`]);
  const url = `${MODRINTH}/search?query=${encodeURIComponent(query || '')}&facets=${encodeURIComponent(JSON.stringify(facets))}`
    + `&limit=24&offset=${offset}&index=${query ? 'relevance' : 'downloads'}`;
  const r = await getJson(url);
  const skip = new Set(['fabric', 'quilt', 'forge', 'neoforge', 'iris', 'optifine', 'minecraft', 'canvas', 'vanilla']);
  return {
    total: r.total_hits,
    hits: r.hits.map(h => ({
      id: h.project_id, slug: h.slug, title: h.title, description: h.description, icon: h.icon_url,
      downloads: h.downloads, author: h.author, tags: (h.display_categories || h.categories || []).filter(c => !skip.has(c)).slice(0, 3)
    }))
  };
}

// ---------- Texturepacks & Shader ----------
const mapFile = (gameDir, type) => path.join(gameDir, TYPES[type].folder, '.soulsteal-content.json');

async function installFile(type, gameDir, gameVersion, projectId, title) {
  const t = TYPES[type];
  const q = `loaders=${encodeURIComponent(JSON.stringify(t.loaders))}&game_versions=${encodeURIComponent(JSON.stringify([gameVersion]))}`;
  const list = await getJson(`${MODRINTH}/project/${encodeURIComponent(projectId)}/version?${q}`);
  const v = list.find(x => x.version_type === 'release') || list[0];
  if (!v) throw new Error(`${title} gibt es nicht für ${gameVersion}.`);
  const file = v.files.find(f => f.primary) || v.files[0];
  const dir = path.join(gameDir, t.folder);
  fs.mkdirSync(dir, { recursive: true });
  const dest = inside(dir, file.filename);
  if (!dest) throw new Error('Ungültiger Dateiname');
  await download(file.url, dest, file.hashes.sha1);
  const map = readJson(mapFile(gameDir, type), {});
  map[projectId] = { title, file: file.filename };
  fs.writeFileSync(mapFile(gameDir, type), JSON.stringify(map, null, 2));
  return { count: 1, file: file.filename };
}

function installedIds(type, gameDir) {
  return Object.keys(readJson(mapFile(gameDir, type), {}));
}

// ---------- Icons & Namen direkt aus den Mod-/Pack-Dateien ----------
function pickIcon(icon) {
  if (!icon) return null;
  if (typeof icon === 'string') return icon;
  const keys = Object.keys(icon).map(Number).filter(n => !isNaN(n)).sort((a, b) => a - b);
  if (!keys.length) return null;
  return icon[String(keys.find(k => k >= 64) || keys[keys.length - 1])];
}
function readMeta(full, type) {
  const out = {};
  try {
    let get;
    if (fs.statSync(full).isDirectory()) get = n => { const f = inside(full, n); return f && fs.existsSync(f) ? fs.readFileSync(f) : null; };
    else { const z = new AdmZip(full); get = n => { const e = z.getEntry(String(n).replace(/^\.?\//, '')); return e ? e.getData() : null; }; }
    const json = b => JSON.parse(b.toString('utf8').replace(/^﻿/, '').replace(/[\u0000-\u001f]+/g, ' '));
    let iconPath = null;
    if (type === 'mod') {
      const fj = get('fabric.mod.json'), qj = !fj && get('quilt.mod.json');
      if (fj) { const j = json(fj); out.name = j.name || j.id; out.version = j.version; iconPath = pickIcon(j.icon); }
      else if (qj) { const q = json(qj).quilt_loader || {}; out.name = q.metadata?.name || q.id; out.version = q.version; iconPath = pickIcon(q.metadata?.icon); }
    } else if (type === 'resourcepack' || type === 'shader') iconPath = 'pack.png';
    if (out.version && /\$|\{/.test(out.version)) delete out.version;
    const buf = iconPath && get(iconPath);
    if (buf) {
      let img = nativeImage.createFromBuffer(buf);
      if (!img.isEmpty()) {
        if (img.getSize().width > 96) img = img.resize({ width: 96, height: 96, quality: 'best' });
        out.icon = img.toDataURL();
      }
    }
  } catch { /* kaputte Datei – dann eben ohne Icon */ }
  return out;
}

function listFolder(type, gameDir) {
  const dir = path.join(gameDir, TYPES[type].folder);
  if (!fs.existsSync(dir)) return [];
  const map = readJson(mapFile(gameDir, type), {});
  const titles = {};
  Object.values(map).forEach(m => { titles[m.file] = m.title; });
  const cacheFile = path.join(dir, '.soulsteal-meta.json');
  const cache = readJson(cacheFile, {}); const used = new Set(); let dirty = false;
  const list = fs.readdirSync(dir, { withFileTypes: true })
    .filter(e => !e.name.startsWith('.'))
    .filter(e => e.isDirectory() || /\.(zip|jar)(\.disabled)?$/i.test(e.name))
    .map(e => {
      const full = path.join(dir, e.name);
      const st = fs.statSync(full);
      const base = e.name.replace(/\.disabled$/, '');
      const key = base + '|' + (e.isDirectory() ? 'dir' : st.size);
      if (!cache[key]) { cache[key] = readMeta(full, type); dirty = true; }
      used.add(key);
      const m = cache[key];
      return { name: e.name, title: titles[base] || base.replace(/\.(zip|jar)$/i, ''), size: e.isDirectory() ? 0 : st.size, disabled: e.name.endsWith('.disabled'), folder: e.isDirectory(),
        icon: m.icon || null, modName: m.name || null, modVersion: m.version || null };
    })
    .sort((a, b) => (a.modName || a.title).localeCompare(b.modName || b.title));
  for (const k of Object.keys(cache)) if (!used.has(k)) { delete cache[k]; dirty = true; }
  if (dirty) try { fs.writeFileSync(cacheFile, JSON.stringify(cache)); } catch {}
  return list;
}

function toggleFile(type, gameDir, name, on) {
  const dir = path.join(gameDir, TYPES[type].folder);
  const src = inside(dir, name);
  if (!src) return;
  const base = name.replace(/\.disabled$/, '');
  const dest = inside(dir, on ? base : base + '.disabled');
  if (src !== dest && fs.existsSync(src)) fs.renameSync(src, dest);
}

function removeFile(type, gameDir, name) {
  const dir = path.join(gameDir, TYPES[type].folder);
  const p = inside(dir, name);
  if (!p || !fs.existsSync(p)) return;
  fs.rmSync(p, { recursive: true, force: true });
  const map = readJson(mapFile(gameDir, type), null);
  if (map) {
    const base = name.replace(/\.disabled$/, '');
    for (const k of Object.keys(map)) if (map[k].file === base) delete map[k];
    fs.writeFileSync(mapFile(gameDir, type), JSON.stringify(map, null, 2));
  }
}

// ---------- Modpacks (.mrpack) ----------
async function installModpack(projectId, instancesDir, progress) {
  const project = await getJson(`${MODRINTH}/project/${encodeURIComponent(projectId)}`);
  const versions = await getJson(`${MODRINTH}/project/${encodeURIComponent(projectId)}/version?loaders=${encodeURIComponent('["fabric"]')}`);
  const v = versions.find(x => x.version_type === 'release') || versions[0];
  if (!v) throw new Error('Dieses Modpack gibt es nicht für Fabric.');
  const file = v.files.find(f => f.primary) || v.files[0];
  const id = 'pack-' + Date.now().toString(36);
  const gameDir = path.join(instancesDir, id);
  fs.mkdirSync(gameDir, { recursive: true });
  const tmp = path.join(gameDir, '.modpack.mrpack');
  progress({ stage: 'Lade Modpack…', done: 0, total: 1 });
  await download(file.url, tmp, file.hashes.sha1);

  const AdmZip = require('adm-zip');
  const zip = new AdmZip(tmp);
  const indexEntry = zip.getEntry('modrinth.index.json');
  if (!indexEntry) throw new Error('Ungültiges Modpack');
  const index = JSON.parse(indexEntry.getData().toString('utf8'));
  const gameVersion = index.dependencies?.minecraft;
  const fabricLoader = index.dependencies?.['fabric-loader'];
  if (!gameVersion || !fabricLoader) throw new Error('Nur Fabric-Modpacks werden unterstützt.');

  const files = (index.files || []).filter(f => f.env?.client !== 'unsupported');
  let n = 0;
  for (const f of files) {
    n++;
    progress({ stage: `Modpack: ${n}/${files.length}`, done: n, total: files.length });
    const dest = inside(gameDir, f.path);
    if (!dest || !f.downloads?.length) continue;
    await download(f.downloads[0], dest, f.hashes?.sha1);
  }
  for (const prefix of ['overrides/', 'client-overrides/']) {
    for (const e of zip.getEntries()) {
      if (e.isDirectory || !e.entryName.startsWith(prefix)) continue;
      const dest = inside(gameDir, e.entryName.slice(prefix.length));
      if (!dest) continue;
      fs.mkdirSync(path.dirname(dest), { recursive: true });
      fs.writeFileSync(dest, e.getData());
    }
  }
  fs.unlinkSync(tmp);
  return {
    id, name: project.title.slice(0, 40), gameVersion, fabricLoader, base: 'modpack', custom: true,
    icon: project.icon_url || '', modpack: { projectId, versionId: v.id, version: v.version_number }, created: Date.now()
  };
}

// ---------- Profil-Infos ----------
async function dirSize(dir) {
  let total = 0;
  const walk = async d => {
    let entries;
    try { entries = await fs.promises.readdir(d, { withFileTypes: true }); } catch { return; }
    for (const e of entries) {
      const p = path.join(d, e.name);
      if (e.isDirectory()) await walk(p);
      else { try { total += (await fs.promises.stat(p)).size; } catch {} }
    }
  };
  await walk(dir);
  return total;
}

function worlds(gameDir) {
  const dir = path.join(gameDir, 'saves');
  if (!fs.existsSync(dir)) return [];
  return fs.readdirSync(dir, { withFileTypes: true }).filter(e => e.isDirectory()).map(e => {
    const p = path.join(dir, e.name);
    let icon = '';
    try { icon = nativeImage.createFromPath(path.join(p, 'icon.png')).toDataURL(); if (icon.length < 30) icon = ''; } catch {}
    let modified = 0;
    try { modified = fs.statSync(path.join(p, 'level.dat')).mtimeMs; } catch { modified = fs.statSync(p).mtimeMs; }
    return { name: e.name, icon, modified };
  }).sort((a, b) => b.modified - a.modified);
}

function screenshots(gameDir, limit = 30) {
  const dir = path.join(gameDir, 'screenshots');
  if (!fs.existsSync(dir)) return [];
  return fs.readdirSync(dir).filter(f => /\.png$/i.test(f))
    .map(f => ({ name: f, path: path.join(dir, f), modified: fs.statSync(path.join(dir, f)).mtimeMs }))
    .sort((a, b) => b.modified - a.modified).slice(0, limit)
    .map(s => {
      let thumb = '';
      try { thumb = nativeImage.createFromPath(s.path).resize({ width: 360 }).toDataURL(); } catch {}
      return { ...s, thumb };
    });
}

function logs(gameDir) {
  try {
    const t = fs.readFileSync(path.join(gameDir, 'logs', 'latest.log'), 'utf8');
    return t.split('\n').slice(-400).join('\n');
  } catch { return ''; }
}

function revealPath(type, gameDir, name) {
  const dir = path.join(gameDir, TYPES[type].folder);
  return inside(dir, name) || dir;
}

module.exports = { revealPath, search, installFile, installedIds, listFolder, toggleFile, removeFile, installModpack, dirSize, worlds, screenshots, logs };
