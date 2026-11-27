// SoulSteal Client – CurseForge (offizielle API mit eigenem Schlüssel)
const fs = require('fs');
const path = require('path');
const { download } = require('./installer');

const API = 'https://api.curseforge.com/v1';
const GAME = 432; // Minecraft
const CLASS = { mod: 6, modpack: 4471, resourcepack: 12, shader: 6552 };
const FOLDER_BY_CLASS = { 6: 'mods', 12: 'resourcepacks', 6552: 'shaderpacks' };
const FABRIC = 4;

function readJson(file, fb) { try { return JSON.parse(fs.readFileSync(file, 'utf8')); } catch { return fb; } }
const inside = (base, p) => { const r = path.resolve(base, p); return r.startsWith(path.resolve(base) + path.sep) ? r : null; };
const sha1Of = f => (f.hashes || []).find(h => h.algo === 1)?.value;
const NO_DL = t => `Der Ersteller von „${t}“ erlaubt keine Downloads in anderen Launchern. Lade es direkt auf curseforge.com herunter.`;

class CurseForge {
  constructor(key) { this.key = key || ''; }
  get enabled() { return !!this.key; }

  async req(p, body) {
    const res = await fetch(API + p, {
      method: body ? 'POST' : 'GET',
      headers: { 'x-api-key': this.key, Accept: 'application/json', ...(body ? { 'Content-Type': 'application/json' } : {}) },
      body: body ? JSON.stringify(body) : undefined
    });
    if (res.status === 403) throw new Error('CurseForge hat den API-Schlüssel abgelehnt.');
    if (!res.ok) throw new Error('CurseForge-Fehler (' + res.status + ')');
    return res.json();
  }

  async search(type, query, gameVersion, offset = 0) {
    const p = new URLSearchParams({ gameId: GAME, classId: CLASS[type], sortField: '2', sortOrder: 'desc', pageSize: '24', index: String(Math.min(offset, 9970)) });
    if (query) p.set('searchFilter', query);
    if (gameVersion && type !== 'modpack') p.set('gameVersion', gameVersion);
    if (type === 'mod' || type === 'modpack') p.set('modLoaderType', String(FABRIC));
    const r = await this.req('/mods/search?' + p);
    return {
      total: Math.min(r.pagination?.totalCount || 0, 9990),
      hits: r.data.map(m => ({
        id: 'cf:' + m.id, title: m.name, description: m.summary, icon: m.logo?.thumbnailUrl || '',
        downloads: m.downloadCount, author: m.authors?.[0]?.name || '', tags: (m.categories || []).map(c => c.name).slice(0, 3)
      }))
    };
  }

  async bestFile(modId, gameVersion, fabric) {
    const p = new URLSearchParams({ pageSize: '50' });
    if (gameVersion) p.set('gameVersion', gameVersion);
    if (fabric) p.set('modLoaderType', String(FABRIC));
    const r = await this.req(`/mods/${modId}/files?` + p);
    const files = r.data.filter(f => f.isAvailable !== false && !f.isServerPack).sort((a, b) => new Date(b.fileDate) - new Date(a.fileDate));
    return files.find(f => f.releaseType === 1) || files[0] || null;
  }

  async installMod(gameDir, gameVersion, cfId, title) {
    const modsDir = path.join(gameDir, 'mods');
    fs.mkdirSync(modsDir, { recursive: true });
    const rootId = Number(String(cfId).replace('cf:', ''));
    const queue = [{ id: rootId, title }];
    const seen = new Set();
    const files = [];
    while (queue.length) {
      const it = queue.shift();
      if (seen.has(it.id)) continue;
      seen.add(it.id);
      const f = await this.bestFile(it.id, gameVersion, true);
      const isRoot = it.id === rootId;
      if (!f) { if (isRoot) throw new Error(`${title} gibt es nicht für ${gameVersion}.`); continue; }
      if (!f.downloadUrl) { if (isRoot) throw new Error(NO_DL(title)); continue; }
      files.push({ url: f.downloadUrl, filename: f.fileName, sha1: sha1Of(f) });
      for (const d of f.dependencies || []) if (d.relationType === 3 && !seen.has(d.modId)) queue.push({ id: d.modId, title: 'Abhängigkeit' });
    }
    for (const f of files) {
      const dest = inside(modsDir, f.filename);
      if (dest) await download(f.url, dest, f.sha1);
    }
    const userFile = path.join(modsDir, '.soulsteal-user.json');
    const user = readJson(userFile, {});
    user['cf:' + rootId] = { title, files: files.map(f => f.filename) };
    fs.writeFileSync(userFile, JSON.stringify(user, null, 2));
    return { count: files.length };
  }

  async installFile(type, gameDir, gameVersion, cfId, title) {
    const id = Number(String(cfId).replace('cf:', ''));
    const f = await this.bestFile(id, gameVersion, false);
    if (!f) throw new Error(`${title} gibt es nicht für ${gameVersion}.`);
    if (!f.downloadUrl) throw new Error(NO_DL(title));
    const dir = path.join(gameDir, type === 'shader' ? 'shaderpacks' : 'resourcepacks');
    fs.mkdirSync(dir, { recursive: true });
    const dest = inside(dir, f.fileName);
    if (!dest) throw new Error('Ungültiger Dateiname');
    await download(f.downloadUrl, dest, sha1Of(f));
    const mapFile = path.join(dir, '.soulsteal-content.json');
    const map = readJson(mapFile, {});
    map['cf:' + id] = { title, file: f.fileName };
    fs.writeFileSync(mapFile, JSON.stringify(map, null, 2));
    return { count: 1 };
  }

  async installModpack(cfId, instancesDir, progress) {
    const id = Number(String(cfId).replace('cf:', ''));
    const mod = (await this.req(`/mods/${id}`)).data;
    const f = await this.bestFile(id, null, false);
    if (!f) throw new Error('Keine Datei für dieses Modpack gefunden.');
    if (!f.downloadUrl) throw new Error(NO_DL(mod.name));
    const pid = 'pack-' + Date.now().toString(36);
    const gameDir = path.join(instancesDir, pid);
    fs.mkdirSync(gameDir, { recursive: true });
    const tmp = path.join(gameDir, '.modpack.zip');
    progress({ stage: 'Lade Modpack…', done: 0, total: 1 });
    await download(f.downloadUrl, tmp, sha1Of(f));

    const AdmZip = require('adm-zip');
    const zip = new AdmZip(tmp);
    const mEntry = zip.getEntry('manifest.json');
    if (!mEntry) throw new Error('Ungültiges Modpack');
    const manifest = JSON.parse(mEntry.getData().toString('utf8'));
    const gameVersion = manifest.minecraft?.version;
    const loaders = manifest.minecraft?.modLoaders || [];
    const loader = loaders.find(l => l.primary) || loaders[0];
    if (!gameVersion || !loader || !String(loader.id).startsWith('fabric-')) throw new Error('Nur Fabric-Modpacks werden unterstützt.');
    const fabricLoader = String(loader.id).slice('fabric-'.length);

    const wanted = (manifest.files || []).filter(x => x.required !== false);
    const fileIds = wanted.map(x => x.fileID);
    const modIds = [...new Set(wanted.map(x => x.projectID))];
    const infos = fileIds.length ? (await this.req('/mods/files', { fileIds })).data : [];
    const mods = modIds.length ? (await this.req('/mods', { modIds })).data : [];
    const classOf = {};
    mods.forEach(m => { classOf[m.id] = m.classId; });

    const skipped = [];
    let n = 0;
    for (const info of infos) {
      n++;
      progress({ stage: `Modpack: ${n}/${infos.length}`, done: n, total: infos.length });
      if (!info.downloadUrl) { skipped.push(info.fileName); continue; }
      const folder = FOLDER_BY_CLASS[classOf[info.modId]] || 'mods';
      const dest = inside(path.join(gameDir, folder), info.fileName);
      if (dest) await download(info.downloadUrl, dest, sha1Of(info));
    }
    const over = (manifest.overrides || 'overrides') + '/';
    for (const e of zip.getEntries()) {
      if (e.isDirectory || !e.entryName.startsWith(over)) continue;
      const dest = inside(gameDir, e.entryName.slice(over.length));
      if (!dest) continue;
      fs.mkdirSync(path.dirname(dest), { recursive: true });
      fs.writeFileSync(dest, e.getData());
    }
    fs.unlinkSync(tmp);
    return {
      id: pid, name: (manifest.name || mod.name).slice(0, 40), gameVersion, fabricLoader, base: 'modpack', custom: true,
      icon: mod.logo?.thumbnailUrl || '', modpack: { projectId: 'cf:' + id, version: manifest.version || f.displayName }, created: Date.now(), skipped
    };
  }
}

module.exports = { CurseForge };
