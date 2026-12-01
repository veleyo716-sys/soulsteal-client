// SoulSteal Client – Browse (Modpacks, Mods, Texturepacks, Shader) & Profilseite
(() => {
  const CT = { modpack: 'Modpacks', mod: 'Mods', resourcepack: 'Texturepacks', shader: 'Shader' };
  const packButtons = new Map();
  let sources = { modrinth: true, curseforge: false };
  const sourcesReady = soul.contentSources().then(x => { sources = x; }).catch(() => {});
  const SRC = { modrinth: 'Modrinth', curseforge: 'CurseForge' };

  const fmtSize = b => b >= 1e9 ? (b / 1e9).toFixed(2) + ' GB' : b >= 1e6 ? (b / 1e6).toFixed(1) + ' MB' : b >= 1e3 ? Math.round(b / 1e3) + ' KB' : b + ' B';
  const fmtDur = ms => { const m = Math.round(ms / 60000); if (m < 1) return '–'; const h = Math.floor(m / 60); return h ? `${h} Std ${m % 60} Min` : `${m} Min`; };
  const fmtAgo = t => {
    if (!t) return 'Noch nie';
    const m = Math.round((Date.now() - t) / 60000);
    if (m < 1) return 'Gerade eben';
    if (m < 60) return `Vor ${m} Min`;
    const h = Math.round(m / 60); if (h < 24) return `Vor ${h} Std`;
    const d = Math.round(h / 24); return d === 1 ? 'Gestern' : `Vor ${d} Tagen`;
  };

  soul.on('mpprogress', p => {
    const btn = packButtons.get(p.id);
    if (btn) btn.textContent = p.total > 1 ? `${p.done}/${p.total}` : 'Lädt…';
  });

  // ================= Content-Browser =================
  function createBrowser(root, opts) {
    const st = { type: opts.type || opts.types[0], query: '', offset: 0, installed: new Set(), source: 'modrinth' };
    root.innerHTML = `
      <div class="cb-top">
        <div class="cb-tabs">${opts.types.length > 1 ? opts.types.map(t => `<button class="cb-tab" data-t="${t}">${CT[t]}</button>`).join('') : ''}</div>
        <div class="cb-src">
          <button class="src active" data-src="modrinth">Modrinth</button>
          <button class="src cf" data-src="curseforge" disabled title="CurseForge ist nicht eingerichtet">CurseForge</button>
        </div>
      </div>
      <div class="cb-bar">
        <input class="cb-q" />
        <button class="btn-ghost cb-go">Suchen</button>
        ${opts.pid ? '' : '<label class="cb-target"><span>Installieren in</span><select class="cb-pid"></select></label>'}
      </div>
      <div class="cb-list"></div>
      <div class="browse-more"><button class="btn-ghost cb-more hidden">Mehr laden</button></div>`;
    const q = s => root.querySelector(s);
    const sel = q('.cb-pid');
    const pid = () => opts.pid || (sel && sel.value) || currentProfile().id;

    function fillTargets() {
      if (!sel) return;
      const keep = sel.value;
      sel.innerHTML = state.profiles.map(p => `<option value="${esc(p.id)}">${esc(p.name)} (${esc(p.gameVersion)})</option>`).join('');
      sel.value = state.profiles.some(p => p.id === keep) ? keep : currentProfile().id;
    }
    function paintTabs() {
      root.querySelectorAll('.cb-tab').forEach(b => b.classList.toggle('active', b.dataset.t === st.type));
      if (q('.cb-target')) q('.cb-target').classList.toggle('hidden', st.type === 'modpack');
      q('.cb-q').placeholder = `${CT[st.type]} auf ${SRC[st.source]} suchen…`;
      root.querySelectorAll('.src').forEach(b => b.classList.toggle('active', b.dataset.src === st.source));
    }
    let loading = false, hasMore = false;
    async function load(reset) {
      if (loading && !reset) return;
      loading = true;
      try { await loadInner(reset); } finally { loading = false; }
    }
    async function loadInner(reset) {
      const list = q('.cb-list');
      const ticket = st.ticket = (st.ticket || 0) + 1;
      if (reset) { st.offset = 0; list.classList.add('searching'); if (!list.children.length || list.querySelector('.muted')) list.innerHTML = '<div class="skel"></div><div class="skel"></div><div class="skel"></div>'; }
      const [r, ids] = await Promise.all([soul.contentSearch(st.type, st.query, st.offset, pid(), st.source), soul.contentInstalled(st.type, pid())]);
      if (ticket !== st.ticket) return;
      list.classList.remove('searching');
      st.installed = new Set(ids);
      if (reset) list.innerHTML = '';
      if (!r.ok) { list.innerHTML = `<p class="muted">Fehler: ${esc(r.error)}</p>`; return; }
      if (!r.hits.length && reset) list.innerHTML = '<p class="muted">Nichts gefunden.</p>';
      r.hits.forEach((m, i) => { const c = card(m, st.type); c.style.setProperty('--i', Math.min(i, 12)); list.appendChild(c); });
      st.offset += r.hits.length;
      hasMore = st.offset < r.total;
      q('.cb-more').classList.toggle('hidden', !hasMore);
      q('.browse-more').classList.toggle('done', !hasMore && st.offset > 0);
      if (opts.onCount) opts.onCount(st.offset, r.total);
    }
    // Sobald das Listen-Ende sichtbar wird: automatisch die nächsten Mods laden
    if ('IntersectionObserver' in window) {
      new IntersectionObserver(es => {
        if (es.some(e => e.isIntersecting) && hasMore && !loading) load(false);
      }, { rootMargin: '300px' }).observe(q('.browse-more'));
    }
    function card(m, type) {
      const el = document.createElement('div');
      el.className = 'bmod';
      el.innerHTML = `
        ${m.icon ? `<img src="${esc(m.icon)}" alt="" loading="lazy" />` : `<div class="noicon">${esc(m.title[0])}</div>`}
        <div class="bmod-info">
          <b>${esc(m.title)}</b>
          <small>von ${esc(m.author)} · ${fmt(m.downloads)} Downloads</small>
          <p>${esc(m.description)}</p>
          <div class="tags">${m.tags.map(t => `<span>${esc(t)}</span>`).join('')}</div>
        </div>
        <button class="bmod-btn"></button>`;
      const btn = el.querySelector('.bmod-btn');
      const paint = () => {
        const on = st.installed.has(m.id);
        btn.classList.toggle('installed', on);
        btn.textContent = on ? 'Installiert ✓' : 'Installieren';
        btn.title = on && type === 'mod' ? 'Klicken zum Entfernen' : '';
      };
      paint();
      btn.onclick = async () => {
        if (st.installed.has(m.id)) {
          if (type === 'mod') {
            await soul.browseRemove(m.id, pid());
            st.installed.delete(m.id); paint(); toast(`${m.title} entfernt`);
            opts.onChange && opts.onChange();
          } else if (type !== 'modpack') toast('Entfernen kannst du auf der Profilseite.');
          return;
        }
        btn.disabled = true; btn.textContent = 'Lädt…';
        if (type === 'modpack') packButtons.set(m.id, btn);
        const res = await soul.contentInstall(type, m.id, m.title, pid());
        packButtons.delete(m.id);
        btn.disabled = false;
        if (!res.ok) { toast(res.error, true); paint(); return; }
        st.installed.add(m.id); paint();
        if (type === 'modpack') {
          state.profiles = res.profiles; state.settings = res.settings;
          renderProfiles(); renderProfileList(); fillTargets();
          const sk = res.profile?.skipped?.length || 0;
          toast(sk ? `Modpack „${m.title}“ installiert – ${sk} Datei(en) erlaubt der Ersteller nicht, die fehlen` : `Modpack „${m.title}“ installiert – neues Profil erstellt`, sk > 0);
        } else toast(`${m.title} installiert`);
        opts.onChange && opts.onChange();
      };
      return el;
    }

    root.querySelectorAll('.cb-tab').forEach(b => b.onclick = () => { st.type = b.dataset.t; paintTabs(); load(true); });
    q('.cb-go').onclick = () => { st.query = q('.cb-q').value.trim(); load(true); };
    q('.cb-q').onkeydown = e => { if (e.key === 'Enter') { clearTimeout(st.qt); q('.cb-go').click(); } };
    q('.cb-q').oninput = () => { clearTimeout(st.qt); st.qt = setTimeout(() => { const v = q('.cb-q').value.trim(); if (v !== st.query) { st.query = v; load(true); } }, 280); };
    q('.cb-more').onclick = () => load(false);
    if (sel) sel.onchange = () => load(true);
    root.querySelectorAll('.src').forEach(b => b.onclick = () => {
      if (b.disabled || st.source === b.dataset.src) return;
      st.source = b.dataset.src; paintTabs(); load(true);
    });
    sourcesReady.then(() => {
      const cfb = root.querySelector('.src.cf');
      cfb.disabled = !sources.curseforge;
      cfb.title = sources.curseforge ? '' : 'CurseForge ist nicht eingerichtet';
    });
    fillTargets(); paintTabs();
    return { refresh() { fillTargets(); load(true); } };
  }

  // Browse-Seite
  let mainBrowser = null;
  document.querySelector('.nav[data-view="browse"]').addEventListener('click', () => {
    if (!mainBrowser) mainBrowser = createBrowser($('#browse-root'), { types: ['modpack', 'mod', 'resourcepack', 'shader'] });
    mainBrowser.refresh();
  });
  window.refreshBrowser = () => { if (mainBrowser) mainBrowser.refresh(); };

  // ================= Profilseite =================
  const pp = { id: null, sec: 'mod' };
  const prof = () => state.profiles.find(p => p.id === pp.id);
  const iconHtml = p => p.icon ? `<img src="${esc(p.icon)}" alt="" />` : p.custom ? esc(p.name[0].toUpperCase()) : LANTERN;

  function paintIcon(p) {
    $('#pp-icon').innerHTML = iconHtml(p) + `<span class="pp-edit">✎<small>Bild ändern</small></span>` +
      (p.customIcon ? `<button class="pp-reset" title="Standardbild">↺</button>` : '');
    const rs = $('#pp-icon .pp-reset');
    if (rs) rs.onclick = async e => { e.stopPropagation(); await soul.profileResetIcon(p.id); delete p.icon; delete p.customIcon; afterIcon(p); toast('Standardbild wiederhergestellt'); };
  }
  function afterIcon(p) {
    if (pp.id === p.id) paintIcon(p);
    try { renderProfiles(); } catch {} try { renderProfileList(); } catch {}
  }
  $('#pp-icon').onclick = async () => {
    const p = prof(); if (!p) return;
    try {
      const ic = await soul.profileSetIcon(p.id);
      if (!ic) return;
      p.icon = ic; p.customIcon = true; afterIcon(p); toast('Profilbild geändert');
    } catch (e) { toast(String(e.message || e).replace(/^Error invoking remote method '[^']+': (Error: )?/, ''), true); }
  };

  window.openProfilePage = id => {
    pp.id = id;
    const p = prof();
    if (!p) return;
    $$('.view').forEach(v => v.classList.toggle('active', v.id === 'view-profile'));
    $$('.nav').forEach(n => n.classList.toggle('active', n.dataset.view === 'profiles'));
    $('#pp-crumb').textContent = p.name;
    $('#pp-name').textContent = p.name;
    paintIcon(p);
    const kind = p.base === 'modpack' ? `📦 Modpack ${p.modpack?.version ? 'v' + p.modpack.version : ''}` : p.custom ? '✎ Eigenes Profil' : '🏮 SoulSteal';
    $('#pp-chips').innerHTML = [`🎮 ${p.gameVersion}`, `🧵 Fabric${p.fabricLoader && p.fabricLoader !== 'latest' ? ' ' + p.fabricLoader : ''}`, kind]
      .map(c => `<span class="chip">${esc(c)}</span>`).join('');
    $('#pp-delete').classList.toggle('hidden', !p.custom);
    $('#pp-last').textContent = '…'; $('#pp-time').textContent = '…'; $('#pp-disk').textContent = '…';
    soul.profileInfo(id).then(i => {
      if (pp.id !== id) return;
      $('#pp-last').textContent = fmtAgo(i.lastPlayed);
      $('#pp-time').textContent = fmtDur(i.playtime);
      $('#pp-disk').textContent = fmtSize(i.disk);
    });
    showSec('mod');
  };

  $('#pp-back').onclick = () => goView('profiles');
  $('#pp-folder').onclick = () => soul.profileOpen(pp.id, '');
  $('#pp-play').onclick = async () => {
    if (state.settings.profile !== pp.id) { state.settings = await soul.setSettings({ profile: pp.id }); renderProfiles(); renderMods(); renderStats(); }
    goView('play'); $('#btn-play').click();
  };
  $('#pp-delete').onclick = async () => {
    const b = $('#pp-delete');
    if (b.dataset.confirm !== '1') { b.dataset.confirm = '1'; b.textContent = 'Sicher?'; setTimeout(() => { b.dataset.confirm = ''; b.textContent = '🗑'; }, 3000); return; }
    b.dataset.confirm = ''; b.textContent = '🗑';
    applyProfiles(await soul.profileDelete(pp.id));
    toast('Profil gelöscht');
    goView('profiles');
  };
  $$('.pp-nav').forEach(b => b.onclick = () => showSec(b.dataset.sec));

  function toolbar(addLabel, folder, extra = '') {
    return `<div class="pp-tools">
      <input class="pp-filter" placeholder="Durchsuchen…" />
      ${extra}
      <button class="btn-ghost pp-open">📁 Ordner</button>
      ${addLabel ? `<button class="btn-grad pp-add-btn">${addLabel}</button>` : ''}
    </div>
    <div class="pp-add hidden"></div>
    <div class="pp-list"></div>`;
  }

  function wireToolbar(type, folder, render) {
    const main = $('#pp-main');
    main.querySelector('.pp-open').onclick = () => soul.profileOpen(pp.id, folder);
    main.querySelector('.pp-filter').oninput = render;
    const addBtn = main.querySelector('.pp-add-btn');
    if (addBtn) addBtn.onclick = () => openDrawer(type, render);
    if (addBtn) addBtn.dataset.label = addBtn.textContent;
  }

  // ---------- Seitenleiste zum Hinzufügen (gleitet von rechts herein) ----------
  const DRAWER_TITLE = { mod: 'Mods hinzufügen', resourcepack: 'Texturepacks hinzufügen', shader: 'Shader hinzufügen' };
  function drawerEls() {
    let d = document.getElementById('soul-drawer');
    if (d) return d;
    const bd = document.createElement('div');
    bd.className = 'drawer-backdrop';
    bd.id = 'soul-drawer-bd';
    d = document.createElement('aside');
    d.className = 'drawer';
    d.id = 'soul-drawer';
    d.innerHTML = `<div class="drawer-head"><div><h3 class="drawer-title"></h3><span class="drawer-count muted"></span></div>
      <button class="drawer-x" title="Schließen (Esc)">✕</button></div>
      <div class="drawer-body"></div>
      <button class="drawer-up" title="Nach oben">↑</button>`;
    document.body.append(bd, d);
    const close = () => { d.classList.remove('open'); bd.classList.remove('open'); };
    bd.onclick = close;
    d.querySelector('.drawer-x').onclick = close;
    document.addEventListener('keydown', e => { if (e.key === 'Escape' && d.classList.contains('open')) close(); });
    const body = d.querySelector('.drawer-body'), up = d.querySelector('.drawer-up');
    body.addEventListener('scroll', () => up.classList.toggle('show', body.scrollTop > 400));
    up.onclick = () => body.scrollTo({ top: 0, behavior: 'smooth' });
    return d;
  }
  function openDrawer(type, render) {
    const d = drawerEls(), bd = document.getElementById('soul-drawer-bd');
    const body = d.querySelector('.drawer-body');
    const key = pp.id + ':' + type;
    d.querySelector('.drawer-title').textContent = DRAWER_TITLE[type] || 'Hinzufügen';
    if (d.dataset.key !== key) {
      d.dataset.key = key;
      d.querySelector('.drawer-count').textContent = '';
      createBrowser(body, {
        types: [type], pid: pp.id, onChange: render,
        onCount: (n, total) => { d.querySelector('.drawer-count').textContent = `${n} von ${total.toLocaleString('de-DE')} geladen`; }
      }).refresh();
      body.scrollTop = 0;
    }
    requestAnimationFrame(() => { d.classList.add('open'); bd.classList.add('open'); });
    setTimeout(() => d.querySelector('.cb-q')?.focus(), 250);
  }

  async function showSec(sec) {
    pp.sec = sec;
    $$('.pp-nav').forEach(b => b.classList.toggle('active', b.dataset.sec === sec));
    const main = $('#pp-main');
    const p = prof();
    const id = pp.id;

    if (sec === 'mod') {
      main.innerHTML = toolbar('+ Mods hinzufügen', 'mods');
      const render = async () => {
        if (pp.id !== id || pp.sec !== 'mod') return;
        const f = main.querySelector('.pp-filter').value.trim().toLowerCase();
        const list = main.querySelector('.pp-list');
        if (p.base === 'modpack') {
          const files = (await soul.contentList('mod', id)).filter(x => !f || x.title.toLowerCase().includes(f));
          $('#pp-count').textContent = files.length;
          list.innerHTML = files.length ? `<div class="file-list">${files.map(x => fileRow(x)).join('')}</div>` : emptyNote('Noch keine Mods im Ordner.');
          wireFiles(list, 'mod', render, true);
        } else {
          const user = Object.entries(await soul.browseInstalled(id)).filter(([, u]) => !f || u.title.toLowerCase().includes(f));
          const userHtml = user.length ? `<div class="cat-title">Selbst hinzugefügt</div>${user.map(([mid, u]) => `
            <div class="mod user-mod"><div class="mod-icon">${esc(u.title[0])}</div>
              <div class="mod-info"><b>${esc(u.title)}</b><span>Modrinth</span></div>
              <button class="btn-x" data-rm="${esc(mid)}" title="Entfernen">✕</button></div>`).join('')}` : '';
          list.innerHTML = `<div class="mod-grid">${userHtml}${modCardsHtml(p, f)}</div>`;
          bindToggles(list);
          list.querySelectorAll('[data-rm]').forEach(b => b.onclick = async () => { await soul.browseRemove(b.dataset.rm, id); toast('Mod entfernt'); render(); });
          $('#pp-count').textContent = p.mods.length + user.length;
        }
      };
      wireToolbar('mod', 'mods', render);
      render();
    }

    if (sec === 'resourcepack' || sec === 'shader') {
      const folder = sec === 'shader' ? 'shaderpacks' : 'resourcepacks';
      main.innerHTML = toolbar(sec === 'shader' ? '+ Shader hinzufügen' : '+ Texturepacks hinzufügen', folder);
      const render = async () => {
        if (pp.id !== id || pp.sec !== sec) return;
        const f = main.querySelector('.pp-filter').value.trim().toLowerCase();
        const files = (await soul.contentList(sec, id)).filter(x => !f || x.title.toLowerCase().includes(f));
        const list = main.querySelector('.pp-list');
        const hint = sec === 'shader'
          ? '<p class="muted">Shader brauchen die Mod Iris – in SoulSteal-Profilen ist sie schon drin. Im Spiel: Optionen → Grafik → Shader-Pakete.</p>'
          : '<p class="muted">Aktivieren im Spiel unter Optionen → Ressourcenpakete.</p>';
        list.innerHTML = hint + (files.length ? `<div class="file-list">${files.map(x => fileRow(x, false)).join('')}</div>` : emptyNote(sec === 'shader' ? 'Noch keine Shader.' : 'Noch keine Texturepacks.'));
        wireFiles(list, sec, render, false);
      };
      wireToolbar(sec, folder, render);
      render();
    }

    if (sec === 'worlds') {
      main.innerHTML = '<div class="pp-tools"><button class="btn-ghost pp-open">📁 Welten-Ordner</button></div><div class="pp-list"><p class="muted">Lädt…</p></div>';
      main.querySelector('.pp-open').onclick = () => soul.profileOpen(id, 'saves');
      const w = await soul.profileWorlds(id);
      if (pp.id !== id || pp.sec !== sec) return;
      main.querySelector('.pp-list').innerHTML = w.length ? `<div class="world-grid">${w.map(x => `
        <div class="wcard" data-n="${esc(x.name)}">
          ${x.icon ? `<img src="${x.icon}" alt="" />` : '<div class="wnoicon">🌍</div>'}
          <div><b>${esc(x.name)}</b><small>${esc(fmtAgo(x.modified))}</small></div>
        </div>`).join('')}</div>` : emptyNote('Noch keine Welten – starte das Spiel und erstelle eine.');
      main.querySelectorAll('.wcard').forEach(c => c.onclick = () => soul.profileOpen(id, 'saves/' + c.dataset.n));
    }

    if (sec === 'screens') {
      main.innerHTML = '<div class="pp-tools"><button class="btn-ghost pp-open">📁 Screenshot-Ordner</button></div><div class="pp-list"><p class="muted">Lädt…</p></div>';
      main.querySelector('.pp-open').onclick = () => soul.profileOpen(id, 'screenshots');
      const sh = await soul.profileScreenshots(id);
      if (pp.id !== id || pp.sec !== sec) return;
      main.querySelector('.pp-list').innerHTML = sh.length ? `<div class="shot-grid">${sh.map(x => `
        <div class="shot" data-n="${esc(x.name)}"><img src="${x.thumb}" alt="" /><small>${esc(fmtAgo(x.modified))}</small></div>`).join('')}</div>`
        : emptyNote('Noch keine Screenshots – im Spiel mit F2.');
      main.querySelectorAll('.shot').forEach(c => c.onclick = () => soul.profileOpen(id, 'screenshots', c.dataset.n));
    }

    if (sec === 'logs') {
      main.innerHTML = '<div class="pp-tools"><button class="btn-ghost pp-open">📁 Logs-Ordner</button><button class="btn-ghost pp-reload">↻ Neu laden</button></div><pre class="pp-log">Lädt…</pre>';
      main.querySelector('.pp-open').onclick = () => soul.profileOpen(id, 'logs');
      const load = async () => {
        const t = await soul.profileLogs(id);
        const pre = main.querySelector('.pp-log');
        if (!pre) return;
        pre.textContent = t || 'Noch keine Logs – starte das Spiel einmal.';
        pre.scrollTop = pre.scrollHeight;
      };
      main.querySelector('.pp-reload').onclick = load;
      load();
    }
  }

  const emptyNote = t => `<div class="empty-note">${esc(t)}</div>`;
  // "appleskin-fabric-mc26.2-3.0.10" -> { name: "AppleSkin", version: "3.0.10" }
  const KNOWN = { appleskin: 'AppleSkin', modmenu: 'Mod Menu', entityculling: 'Entity Culling', notenoughanimations: 'Not Enough Animations',
    xaerominimap: "Xaero's Minimap", xaeroworldmap: "Xaero's World Map", voicechat: 'Simple Voice Chat', mousetweaks: 'Mouse Tweaks',
    shieldstatus: 'Shield Status', shieldfixes: 'Shield Fixes', walksylib: 'WalksyLib', keepsneak: 'KeepSneak', modernmaptooltip: 'Modern Map Tooltip',
    ukulib: 'ukulib', yetanotherconfiglibv3: 'YACL', yetanotherconfiglib: 'YACL', marlowscrystaloptimizer: "Marlow's Crystal Optimizer", ukusarmorhud: "uku's Armor HUD", placeholderapi: 'Placeholder API', iris: 'Iris Shaders', sodium: 'Sodium', bobby: 'Bobby', essential: 'Essential', carpet: 'Carpet' };
  function pretty(title) {
    const t = title.replace(/\.(jar|zip)$/i, '');
    const parts = t.split(/[-_+ ]/);
    const words = [];
    let i = 0;
    for (; i < parts.length; i++) {
      const p = parts[i];
      if (/^(mc)?v?\d/i.test(p)) break;
      if (/^(fabric|quilt|forge|neoforge|mc)$/i.test(p) && words.length) continue;
      words.push(p);
    }
    const vers = (t.match(/\d+(?:\.\d+){1,3}/g) || []).filter(v => !/^(26\.\d+|1\.2\d(\.\d+)?)$/.test(v));
    const version = vers[0] || '';
    const key = words.join('').toLowerCase().replace('fabric', '');
    let name = KNOWN[key] || words.map(w => /^(api|hud|ui|hd|pvp|fps|yacl)$/i.test(w) ? w.toUpperCase() : w[0].toUpperCase() + w.slice(1)).join(' ');
    if (!name) name = t;
    return { name, version: version !== name ? version : '' };
  }
  function fileRow(x, toggle = true) {
    const p = pretty(x.title);
    if (x.modName) { p.name = x.modName; if (x.modVersion) p.version = String(x.modVersion).replace(/\+.*$/, ''); }
    return `<div class="frow ${x.disabled ? 'off' : ''}" data-n="${esc(x.name)}">
      <div class="mod-icon ${x.icon ? 'has-img' : ''}">${x.icon ? `<img src="${x.icon}" alt="" loading="lazy" />` : x.folder ? '📁' : esc((p.name[0] || '?').toUpperCase())}</div>
      <div class="mod-info"><b title="${esc(x.title)}">${esc(p.name)}</b>${p.version ? `<span class="vtag">v${esc(p.version)}</span>` : ''}</div>
      <span class="fsize">${x.folder ? 'Ordner' : fmtSize(x.size)}</span>
      ${toggle ? `<input type="checkbox" class="toggle ftoggle" ${x.disabled ? '' : 'checked'} />` : ''}
      <button class="btn-x" title="Löschen">✕</button>
    </div>`;
  }
  function wireFiles(list, type, render) {
    list.querySelectorAll('.frow').forEach(row => {
      const n = row.dataset.n;
      const t = row.querySelector('.ftoggle');
      row.title = 'Doppelklick: Ordner öffnen';
      row.ondblclick = e => { if (e.target.closest('input,button')) return; row.classList.remove('pop'); void row.offsetWidth; row.classList.add('pop'); soul.contentReveal(type, n, pp.id); };
      if (t) t.onchange = async () => { await soul.contentToggle(type, n, t.checked, pp.id); render(); };
      row.querySelector('.btn-x').onclick = async e => {
        const b = e.currentTarget;
        if (b.dataset.confirm !== '1') { b.dataset.confirm = '1'; b.textContent = '?'; setTimeout(() => { b.dataset.confirm = ''; b.textContent = '✕'; }, 2500); return; }
        await soul.contentRemove(type, n, pp.id); toast('Gelöscht'); render();
      };
    });
  }
})();
