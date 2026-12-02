// SoulSteal Client – Hauptprozess
const { app, BrowserWindow, ipcMain, shell, dialog } = require('electron');
const path = require('path');
const fs = require('fs');
const { autoUpdater } = require('electron-updater');
const { AuthManager } = require('./auth');
const inst = require('./installer');
const { SkinManager } = require('./account');
const content = require('./content');
const { CurseForge } = require('./curseforge');
const { DiscordRPC } = require('./discord');
let SECRETS = {};
try { SECRETS = JSON.parse(fs.readFileSync(path.join(__dirname, '..', 'config', 'secrets.json'), 'utf8')); } catch {}
const cf = new CurseForge(SECRETS.curseforgeKey || process.env.CURSEFORGE_KEY || '');

const CONFIG = JSON.parse(fs.readFileSync(path.join(__dirname, '..', 'config', 'soulsteal.config.json'), 'utf8'));
const BUNDLED_PACK = path.join(__dirname, '..', 'config', 'modpack.default.json');

// Alle Spieldaten liegen in %APPDATA%\.soulsteal
const DATA = path.join(app.getPath('appData'), '.soulsteal');
const SHARED = path.join(DATA, 'shared');           // Assets, Libraries, Versionen
const INSTANCES = path.join(DATA, 'instances');     // Ein Ordner pro Profil (mods, saves, options…)
fs.mkdirSync(SHARED, { recursive: true });
fs.mkdirSync(INSTANCES, { recursive: true });

const SETTINGS_FILE = path.join(DATA, 'settings.json');
const defaultSettings = { profile: null, ramGB: 4, toggles: {}, closeOnLaunch: false, jvmArgs: '', lang: 'de', customProfiles: [], discordRpc: true };
let settings = { ...defaultSettings };
try { settings = { ...defaultSettings, ...JSON.parse(fs.readFileSync(SETTINGS_FILE, 'utf8')) }; } catch {}
const saveSettings = () => fs.writeFileSync(SETTINGS_FILE, JSON.stringify(settings, null, 2));

const auth = new AuthManager(DATA, CONFIG.microsoft);
const skins = new SkinManager(DATA, auth);

// ---------------- Discord-Status ----------------
const rpc = new DiscordRPC(CONFIG.discordAppId || '');
const appStart = Date.now();
function discordStatus(playing) {
  if (!settings.discordRpc) { rpc.set(null); return; }
  const base = {
    assets: { large_image: (CONFIG.website || '') + '/lantern.png', large_text: 'SoulSteal Client' },
    buttons: CONFIG.website ? [{ label: 'SoulSteal herunterladen', url: CONFIG.website }] : undefined,
    instance: false
  };
  if (playing) {
    rpc.set({ ...base, details: `Spielt ${playing.name}`, state: `Minecraft ${playing.gameVersion} · Fabric`, timestamps: { start: Date.now() } });
  } else {
    rpc.set({ ...base, details: 'Im Launcher', state: 'Sucht Mods & Seelen', timestamps: { start: appStart } });
  }
}
discordStatus(null);
let win = null;
let pack = null;
let gameRunning = false;

const isOwner = () => !!auth.account && auth.account.name.toLowerCase() === CONFIG.owner.toLowerCase();
const isStaff = () => !!auth.account && (CONFIG.staff || []).map(s => s.toLowerCase()).includes(auth.account.name.toLowerCase());
const send = (ch, data) => win && !win.isDestroyed() && win.webContents.send(ch, data);

function createWindow() {
  win = new BrowserWindow({
    width: 1280, height: 760, minWidth: 1040, minHeight: 640,
    frame: false, backgroundColor: '#07040b', show: false,
    icon: path.join(__dirname, '..', 'build', 'icon.png'),
    webPreferences: {
      preload: path.join(__dirname, 'preload.js'),
      contextIsolation: true, nodeIntegration: false, sandbox: false
    }
  });
  win.loadFile(path.join(__dirname, 'renderer', 'index.html'));
  win.once('ready-to-show', () => win.show());
  win.webContents.setWindowOpenHandler(({ url }) => { shell.openExternal(url); return { action: 'deny' }; });
}

// ---------------- Auto-Update ----------------
function setupUpdater() {
  if (!app.isPackaged) return; // nur in der installierten Version
  autoUpdater.autoDownload = true;
  autoUpdater.autoInstallOnAppQuit = true;
  autoUpdater.on('checking-for-update', () => send('update', { state: 'checking' }));
  autoUpdater.on('update-available', i => send('update', { state: 'available', version: i.version }));
  autoUpdater.on('update-not-available', () => send('update', { state: 'none' }));
  autoUpdater.on('download-progress', p => send('update', { state: 'downloading', percent: Math.round(p.percent) }));
  autoUpdater.on('update-downloaded', i => send('update', { state: 'ready', version: i.version }));
  autoUpdater.on('error', e => send('update', { state: 'error', message: String(e.message || e) }));
  autoUpdater.checkForUpdates().catch(() => {});
  setInterval(() => autoUpdater.checkForUpdates().catch(() => {}), 30 * 60 * 1000);
}

// ---------------- IPC ----------------
ipcMain.handle('app:info', () => ({
  version: app.getVersion(),
  clientName: CONFIG.clientName,
  owner: CONFIG.owner,
  github: CONFIG.github,
  discord: CONFIG.discord,
  dataDir: DATA
}));

ipcMain.handle('win:action', (_e, a) => {
  if (a === 'min') win.minimize();
  if (a === 'max') win.isMaximized() ? win.unmaximize() : win.maximize();
  if (a === 'close') win.close();
});
ipcMain.handle('shell:open', (_e, url) => shell.openExternal(url));
ipcMain.handle('shell:folder', (_e, which, pid) => {
  const id = pid || settings.profile || pack?.profiles[0]?.id;
  const dir = which === 'mods' ? path.join(INSTANCES, id, 'mods') : path.join(INSTANCES, id);
  fs.mkdirSync(dir, { recursive: true });
  return shell.openPath(dir);
});

ipcMain.handle('auth:status', async () => {
  if (!auth.load()) return { loggedIn: false };
  try {
    await auth.refresh();
  } catch (e) {
    logAuth(e);
    // Nur bei echtem Ablauf neu anmelden – bei Netzwerk-Problemen eingeloggt bleiben
    if (e.fatal) return { loggedIn: false, error: 'Microsoft möchte, dass du dich kurz neu anmeldest. Tipp: Bei „Angemeldet bleiben?“ auf „Ja“ klicken – dann passiert das nicht mehr.' };
  }
  return { loggedIn: true, profile: auth.publicProfile(), owner: isOwner(), staff: isStaff() };
});
function logAuth(e) {
  try { fs.appendFileSync(path.join(DATA, 'auth.log'), `${new Date().toISOString()} ${e.fatal ? '[FATAL] ' : ''}${e.message}\n`); } catch {}
}
ipcMain.handle('auth:login', async () => {
  try {
    await auth.login(win);
    return { loggedIn: true, profile: auth.publicProfile(), owner: isOwner(), staff: isStaff() };
  } catch (e) {
    return { loggedIn: false, error: e.message };
  }
});
ipcMain.handle('auth:logout', () => { auth.logout(); return { loggedIn: false }; });

// ---------------- Profile ----------------
function getProfile(id) {
  const custom = (settings.customProfiles || []).find(p => p.id === id);
  if (custom) {
    const base = inst.resolveProfile(pack, pack.profiles[0].id);
    if (custom.base === 'modpack') {
      return { ...custom, loader: 'fabric', fabricLoader: custom.fabricLoader || 'latest', recommendedRamGB: 6, mods: [], extraMods: [], resourcePacks: [] };
    }
    const mods = custom.base === 'empty'
      ? [{ slug: 'fabric-api', name: 'Fabric API', category: 'Core', required: true }]
      : base.mods;
    return {
      ...custom, loader: 'fabric', fabricLoader: 'latest', recommendedRamGB: 4, mods,
      extraMods: custom.base === 'empty' ? [] : base.extraMods,
      resourcePacks: custom.base === 'empty' ? [] : base.resourcePacks
    };
  }
  return inst.resolveProfile(pack, pack.profiles.find(p => p.id === id) ? id : pack.profiles[0].id);
}
const ICONS = path.join(DATA, 'icons');
const iconFile = pid => path.join(ICONS, String(pid).replace(/[^\w.-]/g, '_') + '.png');
function profileIcon(pid) { try { return 'data:image/png;base64,' + fs.readFileSync(iconFile(pid)).toString('base64'); } catch { return null; } }
function allProfiles() {
  return [...pack.profiles.map(p => inst.resolveProfile(pack, p.id)), ...(settings.customProfiles || []).map(p => getProfile(p.id))]
    .map(p => { const ic = profileIcon(p.id); return ic ? { ...p, icon: ic, customIcon: true } : p; });
}
ipcMain.handle('profile:setIcon', async (_e, pid) => {
  const r = await dialog.showOpenDialog(win, { title: 'Profilbild auswählen', filters: [{ name: 'Bilder', extensions: ['png', 'jpg', 'jpeg', 'gif', 'webp', 'bmp'] }], properties: ['openFile'] });
  if (r.canceled || !r.filePaths[0]) return null;
  const { nativeImage } = require('electron');
  let img = nativeImage.createFromPath(r.filePaths[0]);
  if (img.isEmpty()) throw new Error('Das Bild konnte nicht gelesen werden');
  const { width, height } = img.getSize(); const s = Math.min(width, height);
  img = img.crop({ x: Math.floor((width - s) / 2), y: Math.floor((height - s) / 2), width: s, height: s });
  if (s > 256) img = img.resize({ width: 256, height: 256, quality: 'best' });
  fs.mkdirSync(ICONS, { recursive: true });
  fs.writeFileSync(iconFile(pid), img.toPNG());
  return profileIcon(pid);
});
ipcMain.handle('profile:resetIcon', (_e, pid) => { try { fs.unlinkSync(iconFile(pid)); } catch {} return true; });

ipcMain.handle('profile:versions', async () => {
  try {
    const res = await fetch('https://meta.fabricmc.net/v2/versions/game');
    const list = await res.json();
    return list.filter(v => v.stable).slice(0, 40).map(v => v.version);
  } catch { return ['26.3', '26.2', '1.21.11']; }
});
ipcMain.handle('profile:create', (_e, data) => {
  const name = String(data.name || '').trim().slice(0, 32) || 'Neues Profil';
  const id = 'custom-' + Date.now().toString(36);
  const prof = { id, name, gameVersion: String(data.gameVersion), base: data.base === 'empty' ? 'empty' : 'soulsteal', custom: true, created: Date.now() };
  settings.customProfiles = [...(settings.customProfiles || []), prof];
  settings.profile = id;
  saveSettings();
  return { profiles: allProfiles(), settings };
});
ipcMain.handle('profile:delete', (_e, id) => {
  settings.customProfiles = (settings.customProfiles || []).filter(p => p.id !== id);
  if (settings.profile === id) settings.profile = pack.profiles[0].id;
  saveSettings();
  return { profiles: allProfiles(), settings };
});

// ---------------- Inhalte (Modpacks, Texturepacks, Shader) ----------------
const instDir = pid => path.join(INSTANCES, getProfile(pid || settings.profile).id);
ipcMain.handle('content:sources', () => ({ modrinth: true, curseforge: cf.enabled }));
ipcMain.handle('content:search', async (_e, type, query, offset, pid, source) => {
  try {
    const p = getProfile(pid || settings.profile);
    const gv = type === 'modpack' ? null : p.gameVersion;
    const r = source === 'curseforge' ? await cf.search(type, query, gv, offset || 0) : await content.search(type, query, gv, offset || 0);
    return { ok: true, gameVersion: p.gameVersion, ...r };
  } catch (e) { return { ok: false, error: e.message }; }
});
ipcMain.handle('content:installed', (_e, type, pid) => {
  if (type === 'mod') return Object.keys(inst.listUserMods(instDir(pid)));
  if (type === 'modpack') return (settings.customProfiles || []).filter(p => p.modpack).map(p => p.modpack.projectId);
  return content.installedIds(type, instDir(pid));
});
ipcMain.handle('content:install', async (_e, type, id, title, pid) => {
  try {
    const p = getProfile(pid || settings.profile);
    const dir = path.join(INSTANCES, p.id);
    const isCf = String(id).startsWith('cf:');
    if (type === 'mod') return { ok: true, ...(isCf ? await cf.installMod(dir, p.gameVersion, id, title) : await inst.installUserMod(dir, p.gameVersion, id, title)) };
    if (type === 'modpack') {
      const prog = pr => send('mpprogress', { id, ...pr });
      const prof = isCf ? await cf.installModpack(id, INSTANCES, prog) : await content.installModpack(id, INSTANCES, prog);
      settings.customProfiles = [...(settings.customProfiles || []), prof];
      saveSettings();
      return { ok: true, profile: prof, profiles: allProfiles(), settings };
    }
    return { ok: true, ...(isCf ? await cf.installFile(type, dir, p.gameVersion, id, title) : await content.installFile(type, dir, p.gameVersion, id, title)) };
  } catch (e) { return { ok: false, error: e.message }; }
});
ipcMain.handle('content:list', (_e, type, pid) => content.listFolder(type, instDir(pid)));
ipcMain.handle('content:toggle', (_e, type, name, on, pid) => { content.toggleFile(type, instDir(pid), name, on); return true; });
ipcMain.handle('content:reveal', (_e, type, name, pid) => {
  const p = content.revealPath(type, instDir(pid), name);
  if (fs.existsSync(p) && fs.statSync(p).isFile()) { shell.showItemInFolder(p); return true; }
  return shell.openPath(p);
});
ipcMain.handle('content:remove', (_e, type, name, pid) => { content.removeFile(type, instDir(pid), name); return true; });
ipcMain.handle('profile:info', async (_e, pid) => {
  const st = (settings.stats || {})[pid] || {};
  return { lastPlayed: st.lastPlayed || 0, playtime: st.playtime || 0, disk: await content.dirSize(instDir(pid)) };
});
ipcMain.handle('profile:worlds', (_e, pid) => content.worlds(instDir(pid)));
ipcMain.handle('profile:screenshots', (_e, pid) => content.screenshots(instDir(pid)));
ipcMain.handle('profile:logs', (_e, pid) => content.logs(instDir(pid)));
ipcMain.handle('profile:open', (_e, pid, sub, file) => {
  const dir = path.join(instDir(pid), sub || '');
  fs.mkdirSync(dir, { recursive: true });
  return shell.openPath(file ? path.join(dir, path.basename(file)) : dir);
});

// ---------------- Skins & Capes ----------------
const wrap = fn => async (...a) => { try { return { ok: true, data: await fn(...a) }; } catch (e) { return { ok: false, error: e.message }; } };
ipcMain.handle('skins:list', wrap(async () => skins.list()));
ipcMain.handle('skins:add', wrap(async (_e, variant) => {
  const r = await dialog.showOpenDialog(win, { title: 'Skin auswählen', filters: [{ name: 'Minecraft-Skin', extensions: ['png'] }], properties: ['openFile', 'multiSelections'] });
  if (r.canceled) return null;
  return r.filePaths.map(f => skins.addFile(f, variant));
}));
ipcMain.handle('skins:import', wrap(async () => skins.importCurrent()));
ipcMain.handle('skins:apply', wrap(async (_e, id) => skins.apply(id)));
ipcMain.handle('skins:update', wrap(async (_e, id, patch) => skins.update(id, patch)));
ipcMain.handle('skins:remove', wrap(async (_e, id) => skins.remove(id)));
// SoulSteal-Capes: eigene Capes (aus Fotos) liegen in %APPDATA%\.soulsteal\capes
const MYCAPES = path.join(DATA, 'capes');
function myCapes() { try { return JSON.parse(fs.readFileSync(path.join(MYCAPES, 'index.json'), 'utf8')); } catch { return []; } }
function saveMyCapes(list) { fs.mkdirSync(MYCAPES, { recursive: true }); fs.writeFileSync(path.join(MYCAPES, 'index.json'), JSON.stringify(list, null, 2)); }
ipcMain.handle('scapes:state', () => ({ active: settings.soulCape || null }));
ipcMain.handle('scapes:mine', () => myCapes().map(c => {
  let data = ''; try { data = 'data:image/png;base64,' + fs.readFileSync(path.join(MYCAPES, c.file)).toString('base64'); } catch {}
  return { ...c, data };
}).filter(c => c.data));
ipcMain.handle('scapes:save', (_e, name, dataUrl) => {
  const id = 'my-' + Date.now().toString(36);
  fs.mkdirSync(MYCAPES, { recursive: true });
  fs.writeFileSync(path.join(MYCAPES, id + '.png'), Buffer.from(String(dataUrl).replace(/^data:image\/png;base64,/, ''), 'base64'));
  const list = myCapes(); list.unshift({ id, name: String(name || 'Mein Cape').slice(0, 24), file: id + '.png', created: Date.now() }); saveMyCapes(list);
  return { ok: true, id };
});
ipcMain.handle('scapes:delete', (_e, id) => {
  const list = myCapes(); const c = list.find(x => x.id === id);
  if (c) { try { fs.unlinkSync(path.join(MYCAPES, c.file)); } catch {} saveMyCapes(list.filter(x => x.id !== id)); }
  if (settings.soulCape === 'my:' + id) { settings.soulCape = null; saveSettings(); skins.soulCapeWear(null).catch(() => {}); }
  return true;
});
ipcMain.handle('scapes:wear', wrap(async (_e, key, dataUrl) => {
  await skins.soulCapeWear(key ? dataUrl : null);
  settings.soulCape = key || null; saveSettings();
  return true;
}));
ipcMain.handle('capes:list', wrap(async () => skins.capes()));
ipcMain.handle('capes:set', wrap(async (_e, id) => skins.setCape(id)));

ipcMain.handle('pack:load', async () => {
  const r = await inst.loadModpack(CONFIG.modpackUrl, path.join(DATA, 'modpack.cache.json'), BUNDLED_PACK);
  pack = r.pack;
  if (!settings.profile || !allProfiles().find(p => p.id === settings.profile)) {
    settings.profile = pack.profiles[0].id; saveSettings();
  }
  return {
    source: r.source,
    news: pack.news || [],
    profiles: allProfiles(),
    settings
  };
});

ipcMain.handle('settings:set', (_e, patch) => {
  settings = { ...settings, ...patch };
  saveSettings();
  if ('discordRpc' in patch) discordStatus(gameRunning ? getProfile(settings.profile) : null);
  return settings;
});

ipcMain.handle('update:install', () => autoUpdater.quitAndInstall());

// ---------------- Mod-Browser ----------------
function currentInstance(pid) {
  const p = getProfile(pid || settings.profile);
  return { profile: p, dir: path.join(INSTANCES, p.id) };
}
ipcMain.handle('browse:search', async (_e, query, offset, pid) => {
  try {
    const { profile } = currentInstance(pid);
    return { ok: true, gameVersion: profile.gameVersion, ...(await inst.searchModrinth(query, profile.gameVersion, offset || 0)) };
  } catch (e) { return { ok: false, error: e.message }; }
});
ipcMain.handle('browse:installed', (_e, pid) => inst.listUserMods(currentInstance(pid).dir));
ipcMain.handle('browse:install', async (_e, id, title, pid) => {
  try {
    const { profile, dir } = currentInstance(pid);
    const r = await inst.installUserMod(dir, profile.gameVersion, id, title);
    return { ok: true, ...r };
  } catch (e) { return { ok: false, error: e.message }; }
});
ipcMain.handle('browse:remove', (_e, id, pid) => { inst.removeUserMod(currentInstance(pid).dir, id); return { ok: true }; });

ipcMain.handle('game:launch', async () => {
  if (gameRunning) return { ok: false, error: 'Minecraft läuft bereits.' };
  if (!auth.account) return { ok: false, error: 'Bitte zuerst anmelden.' };
  gameRunning = true;
  const progress = p => send('progress', p);
  try {
    await auth.refresh();
    const profile = getProfile(settings.profile);
    const gameDir = path.join(INSTANCES, profile.id);
    fs.mkdirSync(gameDir, { recursive: true });

    progress({ stage: 'Prüfe Java…', percent: 2 });
    const major = await inst.javaMajorFor(profile.gameVersion);
    const javaPath = await inst.ensureJava(DATA, major, progress);

    progress({ stage: 'Installiere Fabric…', percent: 18 });
    const fabricId = await inst.ensureFabric(SHARED, profile.gameVersion, profile.fabricLoader);

    const mods = await inst.syncMods(gameDir, profile, settings.toggles, progress, pack.globalMods);
    if (mods.missing.length) send('log', `[SoulSteal] Noch nicht für ${profile.gameVersion} verfügbar: ${mods.missing.join(', ')}`);
    await inst.syncResourcePacks(gameDir, profile, progress);

    progress({ stage: 'Lade Minecraft-Dateien…', percent: 88 });
    const { Client } = require('minecraft-launcher-core');
    const launcher = new Client();
    launcher.on('progress', e => {
      if (e.total) progress({ stage: `Minecraft: ${e.type} ${e.task}/${e.total}`, percent: 88 + Math.round((e.task / e.total) * 10) });
    });
    launcher.on('debug', d => send('log', String(d)));
    launcher.on('data', d => {
      const s = String(d);
      send('log', s);
      if (s.includes('Setting user:') || s.includes('Backend library')) {
        progress({ stage: 'Minecraft läuft!', percent: 100, running: true });
        if (settings.closeOnLaunch) win.hide();
      }
    });
    const started = Date.now();
    discordStatus(profile);
    launcher.on('close', code => {
      gameRunning = false;
      discordStatus(null);
      settings.stats = settings.stats || {};
      const st = settings.stats[profile.id] || { playtime: 0 };
      st.playtime = (st.playtime || 0) + (Date.now() - started);
      st.lastPlayed = Date.now();
      settings.stats[profile.id] = st;
      saveSettings();
      progress({ stage: code === 0 ? 'Bereit' : `Minecraft beendet (Code ${code})`, percent: 0, done: true });
      if (win.isDestroyed()) return;
      win.show();
    });

    const ram = Math.max(2, Math.min(32, Number(settings.ramGB) || 4));
    const child = await launcher.launch({
      root: SHARED,
      authorization: auth.mclcAuth(),
      version: { number: profile.gameVersion, type: 'release', custom: fabricId },
      memory: { max: ram + 'G', min: '1G' },
      javaPath,
      customArgs: settings.jvmArgs ? settings.jvmArgs.split(' ').filter(Boolean) : [],
      overrides: { gameDirectory: gameDir, detached: false }
    });
    if (!child) throw new Error('Minecraft konnte nicht gestartet werden (siehe Logs).');
    progress({ stage: 'Starte Minecraft…', percent: 99 });
    return { ok: true, missing: mods.missing };
  } catch (e) {
    gameRunning = false;
    progress({ stage: 'Fehler', percent: 0, done: true });
    return { ok: false, error: e.message };
  }
});

// ---------------- Start ----------------
if (!app.requestSingleInstanceLock()) {
  app.quit();
} else {
  app.on('second-instance', () => { if (win) { win.show(); win.focus(); } });
  app.whenReady().then(() => { createWindow(); setupUpdater(); });
  app.on('window-all-closed', () => app.quit());
}
