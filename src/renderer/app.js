// SoulSteal Client – Oberfläche
const $ = s => document.querySelector(s);
const $$ = s => [...document.querySelectorAll(s)];
const esc = s => String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));

let info, state = { profiles: [], settings: {}, news: [] };

function toast(msg, err) {
  const t = $('#toast');
  t.textContent = msg; t.classList.toggle('err', !!err); t.classList.add('show');
  clearTimeout(t._h); t._h = setTimeout(() => t.classList.remove('show'), err ? 6000 : 3200);
}

// ---------- Fenster ----------
$$('[data-win]').forEach(b => b.onclick = () => soul.win(b.dataset.win));

// ---------- Navigation ----------
$$('.nav').forEach(b => b.onclick = () => {
  $$('.nav').forEach(x => x.classList.toggle('active', x === b));
  $$('.view').forEach(v => v.classList.toggle('active', v.id === 'view-' + b.dataset.view));
});

// ---------- Login ----------
function showApp(st) {
  $('#login').classList.add('hidden');
  $('#app').classList.remove('hidden');
  $('#player-name').textContent = st.profile.name;
  const head = $('#player-head');
  head.onerror = () => { head.onerror = null; head.src = 'lantern.png'; };
  head.src = `https://mc-heads.net/avatar/${st.profile.uuid}/64`;
  $('#hello-name').textContent = st.profile.name;
  const body = $('#player-body');
  body.classList.remove('gone');
  body.onerror = () => { body.onerror = () => body.classList.add('gone'); body.src = `https://mc-heads.net/body/MHF_Steve/right`; };
  body.src = `https://mc-heads.net/body/${st.profile.uuid}/right`;
  const rank = $('#player-rank');
  rank.className = 'rank' + (st.owner ? ' owner' : st.staff ? ' staff' : '');
  rank.textContent = st.owner ? 'OWNER' : st.staff ? 'STAFF' : 'PLAYER';
  $$('.owner-only').forEach(e => e.classList.toggle('hidden', !st.owner));
}
function showLogin(err) {
  $('#app').classList.add('hidden');
  $('#login').classList.remove('hidden');
  $('#login-error').textContent = err || '';
}

$('#btn-login').onclick = async () => {
  const b = $('#btn-login');
  b.disabled = true; $('#login-error').textContent = '';
  const st = await soul.login();
  b.disabled = false;
  if (st.loggedIn) { showApp(st); toast(`Willkommen, ${st.profile.name}!`); }
  else showLogin(st.error);
};
$('#btn-logout').onclick = async () => { await soul.logout(); showLogin(); };

// ---------- Modpack ----------
const currentProfile = () => state.profiles.find(p => p.id === state.settings.profile) || state.profiles[0];

function isOn(key, mod) {
  if (mod.required) return true;
  const v = state.settings.toggles?.[key];
  return v ?? (mod.default !== false);
}

function renderProfiles() {
  const sel = $('#profile');
  sel.innerHTML = state.profiles.map(p => `<option value="${esc(p.id)}">${esc(p.name)}</option>`).join('');
  sel.value = currentProfile().id;
  sel.onchange = async () => {
    state.settings = await soul.setSettings({ profile: sel.value });
    renderMods(); renderStats(); renderHome();
  };
  renderHome();
}

// ---------- Startseite: Profil-Karten ----------
function profIcon(p) { return p.icon ? `<img src="${esc(p.icon)}" alt="" />` : p.custom ? esc(p.name[0].toUpperCase()) : LANTERN; }
function renderHome() {
  const p = currentProfile(); if (!p) return;
  $('#home-profile').textContent = p.name;
  const kind = p.base === 'modpack' ? 'Modpack' : p.custom ? 'Eigenes Profil' : 'SoulSteal';
  $('#home-chips').innerHTML = [`Minecraft ${p.gameVersion}`, 'Fabric', kind].map(c => `<span>${esc(c)}</span>`).join('');
  $('#pick-row').innerHTML = state.profiles.map(x => `
    <button class="pick-card ${x.id === p.id ? 'active' : ''}" data-id="${esc(x.id)}">
      <div class="pick-ico">${profIcon(x)}</div>
      <div class="pick-txt"><b>${esc(x.name)}</b><span>${esc(x.gameVersion)} · ${x.base === 'modpack' ? 'Modpack' : x.custom ? 'Eigenes' : 'SoulSteal'}</span></div>
    </button>`).join('') + `<button class="pick-card add" id="pick-add"><div class="pick-ico">+</div><div class="pick-txt"><b>Neues Profil</b><span>Erstellen</span></div></button>`;
  $$('#pick-row .pick-card[data-id]').forEach(c => c.onclick = () => {
    if (c.dataset.id === state.settings.profile) return;
    const sel = $('#profile'); sel.value = c.dataset.id; sel.onchange();
  });
  $('#pick-add').onclick = () => { goView('profiles'); $('#btn-new-profile').click(); };
}

// echte Anzahl aktiver Mods im Profil-Ordner (null = Ordner noch leer)
async function realModCount(pid) {
  try { const l = await soul.contentList('mod', pid); const n = l.filter(x => !x.disabled && !x.folder).length; return n || null; } catch { return null; }
}

function renderStats() {
  const p = currentProfile();
  const mods = p.mods.filter(m => isOn(m.slug, m)).length
    + (p.extraMods || []).filter(m => m.url && isOn('extra:' + m.file, m)).length;
  $('#stat-mods').textContent = mods;
  realModCount(p.id).then(n => { if (n != null && currentProfile().id === p.id) $('#stat-mods').textContent = n; });
  $('#stat-ram').textContent = state.settings.ramGB + ' GB';
}

function modCardsHtml(p, q) {
  const all = [
    ...(p.extraMods || []).map(m => ({ ...m, key: 'extra:' + m.file, exclusive: true, unavailable: !m.url })),
    ...p.mods.map(m => ({ ...m, key: m.slug }))
  ].filter(m => !q || m.name.toLowerCase().includes(q));
  const cats = {};
  all.forEach(m => (cats[m.category || 'Sonstiges'] ||= []).push(m));
  return Object.entries(cats).map(([cat, mods]) => `
    <div class="cat-title">${esc(cat)}</div>
    ${mods.map(m => `
      <div class="mod ${m.exclusive ? 'exclusive' : ''}">
        <div class="mod-icon">${esc(m.name[0])}</div>
        <div class="mod-info">
          <b>${esc(m.name)}</b>
          <span>${m.required ? 'Pflicht' : m.unavailable ? 'Kommt bald' : m.exclusive ? (m.version ? 'Neueste Version · v' + m.version : 'SoulSteal Exklusiv') : 'Modrinth'}</span>
        </div>
        <input type="checkbox" class="toggle" data-key="${esc(m.key)}"
          ${isOn(m.key, m) && !m.unavailable ? 'checked' : ''} ${m.required || m.unavailable ? 'disabled' : ''} />
      </div>`).join('')}
  `).join('');
}
function bindToggles(root) {
  root.querySelectorAll('.toggle[data-key]').forEach(t => t.onchange = async () => {
    const toggles = { ...(state.settings.toggles || {}), [t.dataset.key]: t.checked };
    state.settings = await soul.setSettings({ toggles });
    renderStats();
  });
}
function renderMods() {
  const p = currentProfile();
  $('#mods-profile').textContent = p.name;
  $('#mod-list').innerHTML = modCardsHtml(p, $('#mod-search').value.trim().toLowerCase());
  bindToggles($('#mod-list'));
}
$('#mod-search').oninput = renderMods;

function renderNews() {
  const n = state.news || [];
  $('#news-list').innerHTML = n.map(x => `
    <article class="news-item">
      <time>${esc(x.date)}</time><span class="tag">${esc(x.tag || 'NEWS')}</span>
      <h3>${esc(x.title)}</h3><p>${esc(x.text)}</p>
    </article>`).join('') || '<p class="muted">Noch keine News.</p>';
  $('#news-strip').innerHTML = n.slice(0, 1).map(x => `
    <div class="news-mini"><span class="tag">${esc(x.tag || 'NEWS')}</span><b>${esc(x.title)}</b><p>${esc(x.text)}</p></div>`).join('');
}

function renderSettings() {
  const s = state.settings;
  $('#lang').value = s.lang || 'de';
  window.setLang(s.lang || 'de');
  $('#ram').value = s.ramGB; $('#ram-val').textContent = s.ramGB + ' GB';
  $('#close-on-launch').checked = !!s.closeOnLaunch;
  $('#discord-rpc').checked = s.discordRpc !== false;
  $('#jvm-args').value = s.jvmArgs || '';
}
$('#lang').onchange = async e => { state.settings = await soul.setSettings({ lang: e.target.value }); window.setLang(e.target.value); };
$('#ram').oninput = e => { $('#ram-val').textContent = e.target.value + ' GB'; };
$('#ram').onchange = async e => { state.settings = await soul.setSettings({ ramGB: Number(e.target.value) }); renderStats(); };
$('#discord-rpc').onchange = async e => { state.settings = await soul.setSettings({ discordRpc: e.target.checked }); };
$('#close-on-launch').onchange = async e => { state.settings = await soul.setSettings({ closeOnLaunch: e.target.checked }); };
$('#jvm-args').onchange = async e => { state.settings = await soul.setSettings({ jvmArgs: e.target.value }); };
$('#btn-modfolder').onclick = () => soul.openFolder('mods');
$('#btn-gamefolder').onclick = () => soul.openFolder('game');

// ---------- Owner ----------
$$('[data-owner]').forEach(b => b.onclick = () => {
  const g = info.github, base = `https://github.com/${g.user}/${g.repo}`;
  const links = {
    modpack: `${base}/edit/${g.branch}/modpack/modpack.json`,
    release: `${base}/releases/new`,
    config: `${base}/edit/${g.branch}/config/soulsteal.config.json`,
    repo: base
  };
  soul.open(links[b.dataset.owner]);
});

// ---------- Browse (siehe contentui.js) ----------
const fmt = n => n >= 1e6 ? (n / 1e6).toFixed(1) + ' Mio' : n >= 1e3 ? Math.round(n / 1e3) + 'k' : n;
const browse = { loaded: false };
function browseLoad() { if (window.refreshBrowser) window.refreshBrowser(); }

// ---------- Profile ----------
const LANTERN = '<svg viewBox="0 0 64 64"><use href="#soul-logo"/></svg>';
function goView(v) { document.querySelector(`.nav[data-view="${v}"]`).click(); }
$('#pick-all').onclick = () => goView('profiles');

function applyProfiles(r) {
  state.profiles = r.profiles; state.settings = r.settings;
  renderProfiles(); renderMods(); renderStats(); renderProfileList();
  if (browse.loaded) browseLoad(true);
}

function renderProfileList() {
  const cur = currentProfile().id;
  $('#profile-list').innerHTML = state.profiles.map(p => {
    const modCount = p.mods.length + (p.extraMods || []).filter(m => m.url).length;
    return `
    <div class="pcard ${p.id === cur ? 'active' : ''}" data-id="${esc(p.id)}">
      <div class="picon">${p.icon ? `<img src="${esc(p.icon)}" alt="" />` : p.custom ? esc(p.name[0].toUpperCase()) : LANTERN}</div>
      <div class="pinfo">
        <b>${esc(p.name)}<span class="pbadge ${p.custom ? (p.base === 'modpack' ? 'mp' : '') : 'ss'}">${p.base === 'modpack' ? 'MODPACK' : p.custom ? 'EIGENES' : 'SOULSTEAL'}</span></b>
        <span>${esc(p.gameVersion)} · Fabric · <i class="pcount" data-pid="${esc(p.id)}">${p.base === 'modpack' ? '…' : modCount}</i> Mods</span>
      </div>
      <div class="pactions">
        <button class="btn-grad" data-act="play">▶ Spielen</button>
        <button class="btn-ghost" data-act="mods">Mods</button>
        ${p.custom ? '<button class="btn-ghost btn-danger" data-act="del" title="Profil löschen">🗑</button>' : ''}
      </div>
    </div>`;
  }).join('');
  $$('#profile-list .pcount').forEach(el => realModCount(el.dataset.pid).then(n => { if (n != null) el.textContent = n; else if (el.textContent === '…') el.textContent = '0'; }));
  $$('#profile-list .pcard').forEach(card => {
    const id = card.dataset.id;
    const select = async () => {
      if (state.settings.profile !== id) {
        state.settings = await soul.setSettings({ profile: id });
        renderProfiles(); renderMods(); renderStats(); renderProfileList();
        if (browse.loaded) browseLoad(true);
      }
    };
    card.onclick = () => openProfileMenu(id);
    card.querySelector('[data-act="play"]').onclick = async e => { e.stopPropagation(); await select(); goView('play'); $('#btn-play').click(); };
    card.querySelector('[data-act="mods"]').onclick = e => { e.stopPropagation(); openProfileMenu(id); };
    const del = card.querySelector('[data-act="del"]');
    if (del) del.onclick = async e => {
      e.stopPropagation();
      if (del.dataset.confirm !== '1') { del.dataset.confirm = '1'; del.textContent = 'Sicher?'; setTimeout(() => { del.dataset.confirm = ''; del.textContent = '🗑'; }, 3000); return; }
      applyProfiles(await soul.profileDelete(id));
      toast('Profil gelöscht');
    };
  });
}

let versionsLoaded = false;
$('#btn-new-profile').onclick = async () => {
  $('#new-profile').classList.toggle('hidden');
  if (!versionsLoaded) {
    versionsLoaded = true;
    const vs = await soul.profileVersions();
    $('#np-version').innerHTML = vs.map(v => `<option>${esc(v)}</option>`).join('');
    $('#np-version').value = currentProfile().gameVersion;
  }
  $('#np-name').focus();
};
$('#np-cancel').onclick = () => $('#new-profile').classList.add('hidden');
$('#np-create').onclick = async () => {
  const name = $('#np-name').value.trim();
  if (!name) { toast('Gib deinem Profil einen Namen.', true); return; }
  applyProfiles(await soul.profileCreate({ name, gameVersion: $('#np-version').value, base: $('#np-base').value }));
  $('#np-name').value = '';
  $('#new-profile').classList.add('hidden');
  toast(`Profil „${name}“ erstellt`);
};
document.querySelector('[data-view="profiles"]').addEventListener('click', renderProfileList);

// ---------- Profilseite (siehe contentui.js) ----------
function openProfileMenu(id) { window.openProfilePage(id); }

// ---------- Skins ----------
function drawSkin(canvas, src, slim) {
  const img = new Image();
  img.onload = () => {
    const c = canvas.getContext('2d');
    const S = canvas.width / 16;
    c.imageSmoothingEnabled = false;
    c.clearRect(0, 0, canvas.width, canvas.height);
    const legacy = img.height === 32;
    const aw = slim ? 3 : 4;
    const d = (sx, sy, w, h, dx, dy, flip) => {
      if (flip) { c.save(); c.translate((dx + w) * S, dy * S); c.scale(-1, 1); c.drawImage(img, sx, sy, w, h, 0, 0, w * S, h * S); c.restore(); }
      else c.drawImage(img, sx, sy, w, h, dx * S, dy * S, w * S, h * S);
    };
    d(20, 20, 8, 12, 4, 8);                        // Körper
    d(44, 20, aw, 12, 4 - aw, 8);                  // rechter Arm
    if (legacy) d(44, 20, aw, 12, 12, 8, true); else d(36, 52, aw, 12, 12, 8);
    d(4, 20, 4, 12, 4, 20);                        // rechtes Bein
    if (legacy) d(4, 20, 4, 12, 8, 20, true); else d(20, 52, 4, 12, 8, 20);
    if (!legacy) {                                 // zweite Ebene (Jacke, Ärmel, Hose)
      d(20, 36, 8, 12, 4, 8); d(44, 36, aw, 12, 4 - aw, 8); d(52, 52, aw, 12, 12, 8);
      d(4, 36, 4, 12, 4, 20); d(4, 52, 4, 12, 8, 20);
    }
    d(8, 8, 8, 8, 4, 0); d(40, 8, 8, 8, 4, 0);     // Kopf + Hut
  };
  img.src = src;
}

async function loadSkins() {
  const r = await soul.skinsList();
  if (!r.ok) { $('#skin-list').innerHTML = `<p class="muted">Fehler: ${esc(r.error)}</p>`; return; }
  if (!r.data.length) {
    $('#skin-list').innerHTML = '<div class="empty-note">Noch keine Skins. Klick auf „Aktuellen Skin importieren“ oder füge eine Skin-Datei (.png, 64×64) hinzu.</div>';
    return;
  }
  $('#skin-list').innerHTML = '';
  r.data.forEach(sk => {
    const el = document.createElement('div');
    el.className = 'scard' + (sk.active ? ' active' : '');
    el.innerHTML = `
      ${sk.active ? '<span class="sactive">AKTIV</span>' : ''}
      <canvas width="128" height="256"></canvas>
      <input value="${esc(sk.name)}" maxlength="24" />
      <span class="svariant" title="Klicken zum Wechseln">${sk.variant === 'slim' ? 'Slim' : 'Classic'}</span>
      <div class="sbtns">
        <button class="btn-grad" data-act="apply">Anwenden</button>
        <button class="btn-ghost btn-danger" data-act="del">✕</button>
      </div>`;
    drawSkin(el.querySelector('canvas'), sk.data, sk.variant === 'slim');
    el.querySelector('input').onchange = e => soul.skinsUpdate(sk.id, { name: e.target.value.trim() || 'Skin' });
    el.querySelector('.svariant').onclick = async () => {
      sk.variant = sk.variant === 'slim' ? 'classic' : 'slim';
      await soul.skinsUpdate(sk.id, { variant: sk.variant });
      el.querySelector('.svariant').textContent = sk.variant === 'slim' ? 'Slim' : 'Classic';
      drawSkin(el.querySelector('canvas'), sk.data, sk.variant === 'slim');
    };
    el.querySelector('[data-act="apply"]').onclick = async e => {
      e.target.disabled = true; e.target.textContent = '…';
      const res = await soul.skinsApply(sk.id);
      if (res.ok) {
        toast(`Skin „${sk.name}“ ist jetzt aktiv`);
        $('#player-head').src = `https://mc-heads.net/avatar/${encodeURIComponent($('#player-name').textContent)}/64?t=${Date.now()}`;
        loadSkins();
      } else { toast(res.error, true); e.target.disabled = false; e.target.textContent = 'Anwenden'; }
    };
    el.querySelector('[data-act="del"]').onclick = async () => { await soul.skinsRemove(sk.id); loadSkins(); };
    $('#skin-list').appendChild(el);
  });
}
$('#btn-skin-add').onclick = async () => {
  const r = await soul.skinsAdd($('#skin-variant').value);
  if (!r.ok) toast(r.error, true); else if (r.data) { toast('Skin hinzugefügt'); loadSkins(); }
};
$('#btn-skin-import').onclick = async () => {
  const r = await soul.skinsImport();
  if (!r.ok) toast(r.error, true); else { toast('Aktueller Skin importiert'); loadSkins(); }
};
document.querySelector('[data-view="skins"]').addEventListener('click', loadSkins);

// ---------- Capes ----------
function drawCape(canvas, url) {
  const img = new Image();
  img.onload = () => {
    const c = canvas.getContext('2d');
    const k = img.width / 64;
    c.imageSmoothingEnabled = false;
    c.drawImage(img, 1 * k, 1 * k, 10 * k, 16 * k, 0, 0, canvas.width, canvas.height);
  };
  img.src = url;
}

async function loadCapes() {
  $('#cape-list').innerHTML = '<p class="muted">Lädt…</p>';
  const r = await soul.capesList();
  if (!r.ok) { $('#cape-list').innerHTML = `<p class="muted">Fehler: ${esc(r.error)}</p>`; return; }
  const capes = r.data;
  const noneActive = !capes.some(c => c.active);
  $('#cape-list').innerHTML = '';
  const add = (cape) => {
    const el = document.createElement('div');
    el.className = 'ccard' + ((cape ? cape.active : noneActive) ? ' active' : '');
    el.innerHTML = cape
      ? `<canvas width="100" height="160"></canvas><b>${esc(cape.name)}</b><small>${cape.active ? 'Aktiv' : 'Klicken zum Tragen'}</small>`
      : `<div class="nocape">✕</div><b>Kein Cape</b><small>${noneActive ? 'Aktiv' : 'Cape ausziehen'}</small>`;
    if (cape) drawCape(el.querySelector('canvas'), cape.url);
    el.onclick = async () => {
      const res = await soul.capesSet(cape ? cape.id : null);
      if (res.ok) { toast(cape ? `${cape.name}-Cape angelegt` : 'Cape abgelegt'); loadCapes(); } else toast(res.error, true);
    };
    $('#cape-list').appendChild(el);
  };
  add(null);
  capes.forEach(add);
  if (!capes.length) {
    const n = document.createElement('div');
    n.className = 'empty-note';
    n.style.gridColumn = '1 / -1';
    n.textContent = 'Dein Konto hat noch keine offiziellen Capes. Die gibt es von Mojang, z. B. bei Minecraft-Events oder über Codes.';
    $('#cape-list').appendChild(n);
  }
}
document.querySelector('[data-view="capes"]').addEventListener('click', loadCapes);

// ---------- Spielen ----------
const logs = [];
soul.on('log', line => {
  logs.push(line); if (logs.length > 400) logs.shift();
  $('#logs').textContent = logs.join('\n');
});
soul.on('progress', p => {
  $('#progress-wrap').classList.remove('hidden');
  $('#progress-bar').style.width = (p.percent || 0) + '%';
  $('#progress-text').textContent = p.stage;
  if (p.running) $('.play-text').textContent = 'LÄUFT';
  if (p.done) {
    $('#btn-play').disabled = false;
    $('.play-text').textContent = 'SPIELEN';
    setTimeout(() => $('#progress-wrap').classList.add('hidden'), 2500);
  }
});

$('#btn-play').onclick = async () => {
  $('#btn-play').disabled = true;
  $('.play-text').textContent = 'LÄDT…';
  const r = await soul.launch();
  if (!r.ok) {
    toast(r.error, true);
    $('#btn-play').disabled = false;
    $('.play-text').textContent = 'SPIELEN';
  } else if (r.missing?.length) {
    toast(`${r.missing.length} Mod(s) gibt's noch nicht für diese Version – übersprungen.`);
  }
};

// ---------- Updates ----------
soul.on('update', u => {
  const pill = $('#update-pill');
  pill.classList.remove('hidden', 'ready');
  if (u.state === 'downloading') pill.textContent = `Update lädt… ${u.percent}%`;
  else if (u.state === 'available') pill.textContent = `Update ${u.version} gefunden`;
  else if (u.state === 'ready') {
    pill.textContent = `Update ${u.version} installieren ↻`;
    pill.classList.add('ready');
    pill.onclick = () => soul.installUpdate();
  } else pill.classList.add('hidden');
});

// ---------- Start ----------
(async () => {
  info = await soul.info();
  $('#tb-version').textContent = 'v' + info.version;
  $('#owner-version').textContent = info.version;
  $('#owner-data').textContent = info.dataDir;

  const pack = await soul.loadPack();
  state = { ...state, ...pack };
  $('#pack-source').textContent = pack.source;
  renderProfiles(); renderMods(); renderNews(); renderSettings(); renderStats();

  const st = await soul.authStatus();
  st.loggedIn ? showApp(st) : showLogin(st.error);
})();

// ---------- Themes ----------
(function themesUI() {
  const grid = document.getElementById('theme-grid');
  if (!grid || !window.SoulTheme) return;
  const T = window.SoulTheme;
  function paint() {
    const cur = T.get();
    grid.innerHTML = Object.entries(T.THEMES).map(([id, t]) => `
      <button class="theme-tile ${cur.id === id ? 'on' : ''}" data-id="${id}" style="--t1:${t.c[0]};--t2:${t.c[1]};--t3:${t.c[2]}">
        <span class="tt-swatch"><i></i><i></i><i></i></span><b>${t.name}</b>
      </button>`).join('') + `
      <button class="theme-tile custom ${cur.id === 'custom' ? 'on' : ''}" data-id="custom" style="--t1:${T.colors(cur)[0]};--t2:${T.colors(cur)[1]};--t3:${T.colors(cur)[2]}">
        <span class="tt-swatch"><i></i><i></i><i></i></span><b>Custom</b>
      </button>`;
    const cs = T.colors(cur);
    document.querySelectorAll('#th-custom input').forEach(inp => { inp.value = cs[+inp.dataset.i]; inp.parentElement.style.background = inp.value; });
    grid.querySelectorAll('.theme-tile').forEach(b => b.onclick = () => {
      const id = b.dataset.id;
      T.set(id === 'custom' ? { id: 'custom', c: T.colors(T.get()) } : { id });
      paint();
    });
  }
  document.querySelectorAll('#th-custom input').forEach(inp => inp.oninput = () => {
    const c = [...document.querySelectorAll('#th-custom input')].map(i => i.value);
    inp.parentElement.style.background = inp.value;
    T.set({ id: 'custom', c });
    grid.querySelectorAll('.theme-tile').forEach(b => b.classList.toggle('on', b.dataset.id === 'custom'));
    const cb = grid.querySelector('.custom'); cb.style.setProperty('--t1', c[0]); cb.style.setProperty('--t2', c[1]); cb.style.setProperty('--t3', c[2]);
  });
  document.getElementById('th-reset').onclick = () => { T.set({ id: 'soul' }); paint(); };
  paint();
})();
