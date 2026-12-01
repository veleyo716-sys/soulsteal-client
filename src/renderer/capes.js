// SoulSteal Client – Capes: Minecraft / SoulSteal / Favoriten / Meine Capes + Cape aus Foto
(() => {
  const $ = s => document.querySelector(s);
  const escH = s => String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
  const note = (m, bad) => (window.toast ? window.toast(m, bad) : console.log(m));
  const FAV = 'soulsteal.capeFavs';
  const favs = () => { try { return new Set(JSON.parse(localStorage.getItem(FAV)) || []); } catch { return new Set(); } };
  const setFavs = s => { try { localStorage.setItem(FAV, JSON.stringify([...s])); } catch {} };

  // ---------- Zufall mit Startwert (damit jedes Cape immer gleich aussieht) ----------
  const rng = seed => () => ((seed = (seed * 1664525 + 1013904223) >>> 0) / 4294967296);
  const lantern = new Image(); lantern.src = 'lantern.png';

  // ---------- Eigene SoulSteal-Capes (alle selbst gemacht) ----------
  // Jedes Cape wird auf 20×32 "Pixeln" gemalt und dann scharf hochskaliert.
  const W = 20, H = 32;
  const vgrad = (g, stops) => { const gr = g.createLinearGradient(0, 0, 0, H); stops.forEach(([o, c]) => gr.addColorStop(o, c)); g.fillStyle = gr; g.fillRect(0, 0, W, H); };
  const stars = (g, r, n, col) => { for (let i = 0; i < n; i++) { g.fillStyle = col; g.globalAlpha = .4 + r() * .6; g.fillRect((r() * W) | 0, (r() * H) | 0, 1, 1); } g.globalAlpha = 1; };
  const DESIGNS = [
    { id: 'soul-lantern', name: 'Seelenlaterne', draw(g, r) {
      vgrad(g, [[0, '#14061f'], [1, '#2a0b3d']]); stars(g, r, 14, '#40e0ff');
      const gl = g.createRadialGradient(10, 17, 0, 10, 17, 11); gl.addColorStop(0, 'rgba(64,224,255,.55)'); gl.addColorStop(1, 'rgba(64,224,255,0)');
      g.fillStyle = gl; g.fillRect(0, 0, W, H);
      if (lantern.complete && lantern.naturalWidth) g.drawImage(lantern, 4, 10, 12, 12);
      g.fillStyle = '#b026ff'; g.fillRect(0, H - 2, W, 2); } },
    { id: 'void-rift', name: 'Void Rift', draw(g, r) {
      g.fillStyle = '#05020a'; g.fillRect(0, 0, W, H); stars(g, r, 20, '#9a6bff');
      let x = 10; for (let y = 0; y < H; y++) { x += (r() - .5) * 3; x = Math.max(4, Math.min(15, x));
        g.fillStyle = '#b026ff'; g.fillRect(x | 0, y, 2, 1); g.fillStyle = 'rgba(176,38,255,.35)'; g.fillRect((x | 0) - 1, y, 4, 1); g.fillStyle = '#f0d8ff'; g.fillRect((x | 0) + (y % 3 === 0 ? 1 : 0), y, 1, 1); } } },
    { id: 'aurora', name: 'Aurora', draw(g, r) {
      vgrad(g, [[0, '#020814'], [1, '#06162a']]); stars(g, r, 10, '#fff');
      ['#00ffa8', '#40e0ff', '#b026ff'].forEach((c, k) => { g.fillStyle = c; g.globalAlpha = .55;
        for (let x = 0; x < W; x++) { const y = 8 + k * 6 + Math.sin(x / 2.6 + k) * 2.5; g.fillRect(x, y | 0, 1, 4 + (x % 3)); } });
      g.globalAlpha = 1; } },
    { id: 'ember', name: 'Ember', draw(g, r) {
      vgrad(g, [[0, '#120404'], [.6, '#3a0a06'], [1, '#ff4d1a']]);
      for (let x = 0; x < W; x++) { const h = 6 + r() * 12; g.fillStyle = '#ff7a1a'; g.fillRect(x, H - h, 1, h); g.fillStyle = '#ffd04a'; g.fillRect(x, H - h * .5, 1, h * .5); }
      for (let i = 0; i < 12; i++) { g.fillStyle = r() > .5 ? '#ffb347' : '#ff4d1a'; g.fillRect((r() * W) | 0, (r() * H * .6) | 0, 1, 1); } } },
    { id: 'frostbite', name: 'Frostbite', draw(g, r) {
      vgrad(g, [[0, '#cfefff'], [1, '#3a86c8']]);
      const flake = (cx, cy) => { g.fillStyle = '#fff'; g.fillRect(cx - 2, cy, 5, 1); g.fillRect(cx, cy - 2, 1, 5); g.fillRect(cx - 1, cy - 1, 1, 1); g.fillRect(cx + 1, cy + 1, 1, 1); g.fillRect(cx + 1, cy - 1, 1, 1); g.fillRect(cx - 1, cy + 1, 1, 1); };
      flake(10, 9); flake(5, 20); flake(15, 24); stars(g, r, 16, '#ffffff'); } },
    { id: 'neon-grid', name: 'Neon Grid', draw(g) {
      vgrad(g, [[0, '#1a0233'], [.5, '#3d0a5c'], [.5, '#0a0014'], [1, '#0a0014']]);
      g.fillStyle = '#ffcf4a'; g.beginPath(); g.arc(10, 14, 6, Math.PI, 0); g.fill();
      g.fillStyle = '#ff2d8a'; [10, 12, 14].forEach(y => g.fillRect(3, y, 14, 1));
      g.fillStyle = '#ff2d8a'; for (let y = 17; y < H; y += 3) g.fillRect(0, y, W, 1);
      [-12, -6, 0, 6, 12].forEach(d => { for (let y = 16; y < H; y++) g.fillRect(10 + d * (y - 16) / 10 | 0, y, 1, 1); }); } },
    { id: 'galaxy', name: 'Galaxy', draw(g, r) {
      g.fillStyle = '#05030d'; g.fillRect(0, 0, W, H);
      [['rgba(255,60,220,.55)', 6, 10, 9], ['rgba(90,120,255,.55)', 14, 20, 10], ['rgba(140,60,255,.5)', 8, 26, 7]].forEach(([c, x, y, rr]) => {
        const gr = g.createRadialGradient(x, y, 0, x, y, rr); gr.addColorStop(0, c); gr.addColorStop(1, 'rgba(0,0,0,0)'); g.fillStyle = gr; g.fillRect(0, 0, W, H); });
      stars(g, r, 26, '#ffffff'); } },
    { id: 'blood-moon', name: 'Blood Moon', draw(g, r) {
      vgrad(g, [[0, '#1a0004'], [1, '#4d000c']]); stars(g, r, 8, '#ff9999');
      g.fillStyle = '#ff1e28'; g.beginPath(); g.arc(10, 11, 5.5, 0, Math.PI * 2); g.fill();
      g.fillStyle = '#b3000f'; g.fillRect(8, 9, 2, 2); g.fillRect(12, 12, 2, 1);
      g.fillStyle = '#0a0002'; for (let x = 0; x < W; x++) { const h = 4 + ((x * 7) % 5) + (x % 4 === 0 ? 4 : 0); g.fillRect(x, H - h, 1, h); } } },
    { id: 'toxic', name: 'Toxic', draw(g, r) {
      vgrad(g, [[0, '#0b1a05'], [1, '#183a08']]);
      g.fillStyle = '#b6ff3c'; g.fillRect(0, 0, W, 3);
      for (let x = 0; x < W; x++) { const h = 3 + (r() * 10 | 0); g.fillRect(x, 0, 1, h); if (r() > .7) g.fillRect(x, h + 2, 1, 1); }
      g.fillStyle = '#e6ff50'; g.fillRect(8, 18, 4, 4); g.fillStyle = '#183a08'; g.fillRect(9, 19, 1, 1); g.fillRect(11, 19, 1, 1); g.fillRect(9, 21, 3, 1); } },
    { id: 'sakura', name: 'Sakura', draw(g, r) {
      vgrad(g, [[0, '#ffe3ef'], [1, '#ff9cc8']]);
      g.fillStyle = '#5a2b2b'; g.fillRect(2, 8, 1, 24); g.fillRect(3, 14, 6, 1); g.fillRect(3, 22, 9, 1);
      for (let i = 0; i < 26; i++) { g.fillStyle = r() > .4 ? '#ff5fa2' : '#ffffff'; g.fillRect((r() * W) | 0, (r() * H) | 0, 1 + (r() > .7), 1); } } },
    { id: 'gold-crown', name: 'Gold Crown', draw(g, r) {
      vgrad(g, [[0, '#2b1a00'], [1, '#5c3a00']]);
      g.fillStyle = '#ffbe28'; g.fillRect(4, 13, 12, 6); [4, 9, 15].forEach(x => g.fillRect(x, 9, 1, 4)); g.fillRect(9, 8, 2, 1);
      g.fillStyle = '#fff0a0'; g.fillRect(5, 14, 10, 1); g.fillStyle = '#ff2878'; g.fillRect(9, 15, 2, 2); g.fillStyle = '#40e0ff'; g.fillRect(6, 16, 1, 1); g.fillRect(13, 16, 1, 1);
      stars(g, r, 10, '#ffe08a'); } },
    { id: 'ocean', name: 'Ocean', draw(g, r) {
      vgrad(g, [[0, '#7fd8ff'], [.35, '#0a7bd6'], [1, '#03203f']]);
      for (let k = 0; k < 5; k++) { g.fillStyle = k % 2 ? '#bff4ff' : '#4fc3ff'; for (let x = 0; x < W; x++) g.fillRect(x, 10 + k * 4 + Math.round(Math.sin(x / 1.8 + k) * 1.2), 1, 1); }
      g.fillStyle = '#ffffff'; for (let i = 0; i < 5; i++) g.fillRect((r() * W) | 0, 22 + (r() * 9 | 0), 1, 1); } },
    { id: 'matrix', name: 'Matrix', draw(g, r) {
      g.fillStyle = '#000'; g.fillRect(0, 0, W, H);
      for (let x = 0; x < W; x += 2) { const y0 = (r() * H) | 0, len = 6 + (r() * 14 | 0);
        for (let i = 0; i < len; i++) { g.fillStyle = i === len - 1 ? '#d6ffe4' : `rgba(0,255,102,${(i / len) * .9 + .1})`; g.fillRect(x, (y0 + i) % H, 1, 1); } } } },
    { id: 'rainbow', name: 'Rainbow', draw(g) {
      const c = ['#ff1f4b', '#ff8a00', '#ffd250', '#00e676', '#40e0ff', '#5a78ff', '#b026ff'];
      for (let y = 0; y < H; y++) for (let x = 0; x < W; x++) { g.fillStyle = c[Math.floor((x + y) / 3) % c.length]; g.fillRect(x, y, 1, 1); } } },
    { id: 'shadow-wings', name: 'Shadow Wings', draw(g, r) {
      vgrad(g, [[0, '#1a1a24'], [1, '#050508']]);
      g.fillStyle = '#3a3a52'; for (let i = 0; i < 6; i++) { g.fillRect(9 - i * 1.4 | 0, 8 + i * 2, 2, 7 - i * .6 | 0); g.fillRect(9 + i * 1.4 | 0, 8 + i * 2, 2, 7 - i * .6 | 0); }
      g.fillStyle = '#ff1f4b'; g.fillRect(9, 10, 2, 2); stars(g, r, 6, '#8a8aa8'); } },
    { id: 'soulsteal', name: 'SoulSteal', draw(g, r) {
      const gr = g.createLinearGradient(0, H, W, 0); gr.addColorStop(0, '#ff1f4b'); gr.addColorStop(.55, '#b026ff'); gr.addColorStop(1, '#40e0ff');
      g.fillStyle = gr; g.fillRect(0, 0, W, H); g.fillStyle = 'rgba(0,0,0,.35)'; g.fillRect(2, 2, W - 4, H - 4);
      if (lantern.complete && lantern.naturalWidth) g.drawImage(lantern, 4, 4, 12, 12);
      g.fillStyle = '#fff'; // "SS"
      [[4, 20], [11, 20]].forEach(([x, y]) => { g.fillRect(x, y, 5, 1); g.fillRect(x, y + 1, 1, 2); g.fillRect(x, y + 3, 5, 1); g.fillRect(x + 4, y + 4, 1, 2); g.fillRect(x, y + 6, 5, 1); }); } }
  ];

  // Vorderseite (20×32) -> komplette Minecraft-Cape-Textur (64×32 × S)
  function textureFrom(front, S = 4) {
    const t = document.createElement('canvas'); t.width = 64 * S; t.height = 32 * S;
    const g = t.getContext('2d'); g.imageSmoothingEnabled = false;
    const fw = front.width, fh = front.height;
    const put = (sx, sy, sw, sh, dx, dy, dw, dh, flip, dark) => {
      g.save();
      if (flip) { g.translate((dx + dw) * S, dy * S); g.scale(-1, 1); g.drawImage(front, sx, sy, sw, sh, 0, 0, dw * S, dh * S); }
      else g.drawImage(front, sx, sy, sw, sh, dx * S, dy * S, dw * S, dh * S);
      g.restore();
      if (dark) { g.fillStyle = `rgba(0,0,0,${dark})`; g.fillRect(dx * S, dy * S, dw * S, dh * S); }
    };
    put(0, 0, fw, fh, 1, 1, 10, 16);                       // außen (sieht man von hinten)
    put(0, 0, fw, fh, 12, 1, 10, 16, true, .45);           // innen
    put(0, 0, fw, 1, 1, 0, 10, 1);                         // oben
    put(0, fh - 1, fw, 1, 11, 0, 10, 1);                   // unten
    put(0, 0, 1, fh, 0, 1, 1, 16);                         // Seite links
    put(fw - 1, 0, 1, fh, 11, 1, 1, 16);                   // Seite rechts
    put(0, 0, fw, fh, 22, 0, 24, 22);                      // Elytra
    return t;
  }
  // Foto-Capes in hoher Qualität (8×), aber unter dem Server-Limit bleiben
  function bestTexture(front, pixel) {
    if (pixel) return textureFrom(front, 1).toDataURL('image/png');
    for (const S of [16, 12, 10, 8, 6, 4]) {
      const url = textureFrom(front, S).toDataURL('image/png');
      if (url.length * 0.75 < 390 * 1024) return url;
    }
    return textureFrom(front, 3).toDataURL('image/png');
  }
  function frontOf(design) {
    const c = document.createElement('canvas'); c.width = W; c.height = H;
    design.draw(c.getContext('2d'), rng([...design.id].reduce((a, ch) => a * 31 + ch.charCodeAt(0), 7) >>> 0));
    return c;
  }
  function drawFront(canvas, src) {
    const g = canvas.getContext('2d'); g.imageSmoothingEnabled = src.width > 40; g.imageSmoothingQuality = 'high';
    g.clearRect(0, 0, canvas.width, canvas.height);
    g.drawImage(src, 0, 0, canvas.width, canvas.height);
  }
  function drawFromTexture(canvas, url) {
    const img = new Image();
    img.onload = () => { const g = canvas.getContext('2d'); const k = img.width / 64; g.imageSmoothingEnabled = k > 4; g.imageSmoothingQuality = 'high';
      g.drawImage(img, k, k, 10 * k, 16 * k, 0, 0, canvas.width, canvas.height); };
    img.src = url;
  }

  // ---------- Seite ----------
  const st = { tab: localStorage.getItem('soulsteal.capeTab') || 'soulsteal', mc: null, mine: [], active: null };

  function shell() {
    const v = $('#view-capes');
    if (v.dataset.v2) return;
    v.dataset.v2 = '1';
    v.innerHTML = `
      <div class="view-head"><h2>Capes</h2><button class="btn-grad" id="cape-photo">📷 Cape aus Foto</button></div>
      <div class="cape-tabs">
        <button data-t="soulsteal">✦ SoulSteal Capes</button>
        <button data-t="mine">Meine Capes</button>
        <button data-t="favs">★ Favoriten</button>
        <button data-t="mc">Minecraft</button>
      </div>
      <p class="muted cape-hint" id="cape-hint"></p>
      <div id="cape-list" class="cape-grid"></div>`;
    v.querySelectorAll('.cape-tabs button').forEach(b => b.onclick = () => { st.tab = b.dataset.t; localStorage.setItem('soulsteal.capeTab', st.tab); paint(); });
    $('#cape-photo').onclick = () => openEditor();
  }

  const HINT = {
    soulsteal: 'Eigene SoulSteal-Capes – jeder mit dem SoulSteal Client sieht sie im Spiel. Klick zum Tragen, ★ zum Merken.',
    mine: 'Deine eigenen Capes aus Fotos. Sichtbar für alle SoulSteal-Spieler.',
    favs: 'Deine gemerkten Capes.',
    mc: 'Deine offiziellen Minecraft-Capes – auf jedem Server sichtbar. Ein SoulSteal-Cape wird bei SoulSteal-Spielern darüber angezeigt.'
  };

  async function load() {
    shell();
    $('#cape-list').innerHTML = '<div class="skel"></div>';
    const [mc, mine, state] = await Promise.all([soul.capesList(), soul.scapeMine(), soul.scapeState()]);
    st.mc = mc.ok ? mc.data : null; st.mcErr = mc.ok ? '' : mc.error;
    st.mine = mine || []; st.active = state?.active || null;
    paint();
  }

  function items() {
    const ss = DESIGNS.map(d => ({ key: 'ss:' + d.id, name: d.name, kind: 'ss', design: d }));
    const my = st.mine.map(c => ({ key: 'my:' + c.id, name: c.name, kind: 'my', data: c.data, id: c.id }));
    const mc = (st.mc || []).map(c => ({ key: 'mc:' + c.id, name: c.name, kind: 'mc', url: c.url, id: c.id, active: c.active }));
    return { ss, my, mc };
  }

  function paint() {
    document.querySelectorAll('.cape-tabs button').forEach(b => b.classList.toggle('on', b.dataset.t === st.tab));
    $('#cape-hint').textContent = HINT[st.tab];
    const list = $('#cape-list'); list.innerHTML = '';
    const { ss, my, mc } = items(); const F = favs();
    let show = [];
    if (st.tab === 'soulsteal') show = [{ none: 'ss' }, ...ss];
    if (st.tab === 'mine') show = [{ create: true }, ...my];
    if (st.tab === 'favs') show = [...ss, ...my, ...mc].filter(x => F.has(x.key));
    if (st.tab === 'mc') {
      if (!st.mc) { list.innerHTML = `<p class="muted">Fehler: ${escH(st.mcErr)}</p>`; return; }
      show = [{ none: 'mc' }, ...mc];
    }
    if (!show.length) list.innerHTML = '<p class="muted">Noch keine Favoriten – klick bei einem Cape auf ★.</p>';
    show.forEach((x, i) => list.appendChild(card(x, i, F)));
  }

  function card(x, i, F) {
    const el = document.createElement('div');
    el.style.setProperty('--i', Math.min(i, 14));
    if (x.create) {
      el.className = 'ccard ccreate';
      el.innerHTML = '<div class="nocape plus">＋</div><b>Neues Cape</b><small>Aus einem Foto</small>';
      el.onclick = () => openEditor();
      return el;
    }
    if (x.none) {
      const on = x.none === 'ss' ? !st.active : !(st.mc || []).some(c => c.active);
      el.className = 'ccard' + (on ? ' active' : '');
      el.innerHTML = `<div class="nocape">✕</div><b>Kein Cape</b><small>${on ? 'Aktiv' : 'Cape ausziehen'}</small>`;
      el.onclick = () => wear(x.none === 'ss' ? { kind: 'ss-off' } : { kind: 'mc-off' }, el);
      return el;
    }
    const on = x.kind === 'mc' ? x.active : st.active === x.key;
    el.className = 'ccard' + (on ? ' active' : '');
    el.innerHTML = `<button class="cfav ${F.has(x.key) ? 'on' : ''}" title="Favorit">★</button>
      ${x.kind === 'my' ? '<button class="cdel" title="Löschen">✕</button>' : ''}
      <div class="cape-3d"><canvas width="160" height="256"></canvas></div>
      <b>${escH(x.name)}</b><small>${on ? 'Aktiv' : x.kind === 'mc' ? 'Minecraft' : x.kind === 'my' ? 'Eigenes Cape' : 'SoulSteal'}</small>`;
    const cv = el.querySelector('canvas');
    if (x.kind === 'ss') { const paintIt = () => drawFront(cv, frontOf(x.design)); paintIt(); if (!lantern.complete) lantern.addEventListener('load', paintIt, { once: true }); }
    else drawFromTexture(cv, x.kind === 'my' ? x.data : x.url);
    el.querySelector('.cfav').onclick = e => { e.stopPropagation(); const s = favs(); s.has(x.key) ? s.delete(x.key) : s.add(x.key); setFavs(s); e.currentTarget.classList.toggle('on'); e.currentTarget.classList.add('pop'); if (st.tab === 'favs') paint(); };
    const del = el.querySelector('.cdel');
    if (del) del.onclick = async e => {
      e.stopPropagation(); const b = e.currentTarget;
      if (b.dataset.c !== '1') { b.dataset.c = '1'; b.textContent = '?'; setTimeout(() => { b.dataset.c = ''; b.textContent = '✕'; }, 2500); return; }
      await soul.scapeDelete(x.id); note('Cape gelöscht'); load();
    };
    el.onclick = () => wear(x, el);
    return el;
  }

  async function wear(x, el) {
    if (el.classList.contains('busy')) return;
    el.classList.add('busy');
    let r;
    if (x.kind === 'mc' || x.kind === 'mc-off') {
      r = await soul.capesSet(x.kind === 'mc' ? x.id : null);
      if (r.ok) note(x.kind === 'mc' ? `${x.name}-Cape angelegt` : 'Minecraft-Cape abgelegt');
    } else if (x.kind === 'ss-off') {
      r = await soul.scapeWear(null);
      if (r.ok) note('SoulSteal-Cape abgelegt');
    } else {
      const tex = x.kind === 'ss' ? textureFrom(frontOf(x.design), 4).toDataURL('image/png') : x.data;
      r = await soul.scapeWear(x.key, tex);
      if (r.ok) note(`${x.name} angelegt – im Spiel nach ca. 1 Minute sichtbar`);
    }
    el.classList.remove('busy');
    if (!r.ok) { note(r.error, true); return; }
    load();
  }

  // ---------- Cape aus Foto ----------
  function openEditor() {
    let m = $('#cape-editor');
    if (!m) {
      m = document.createElement('div'); m.id = 'cape-editor'; m.className = 'cedit-wrap';
      m.innerHTML = `
        <div class="cedit">
          <div class="cedit-head"><b>Cape aus Foto</b><button class="cedit-x" title="Schließen">✕</button></div>
          <div class="cedit-body">
            <div class="cedit-left">
              <div class="cedit-stage"><img alt="" draggable="false" /><div class="cedit-frame"></div>
                <div class="cedit-empty"><span>📷</span><b>Foto auswählen</b><small>PNG oder JPG – danach verschieben und zoomen</small></div></div>
              <div class="cedit-tools">
                <span>Zoom</span><input type="range" class="cedit-zoom" min="0.2" max="4" step="0.01" value="1" />
                <label class="cedit-pix"><input type="checkbox" class="toggle" /> Pixel-Look</label>
              </div>
            </div>
            <div class="cedit-right">
              <small class="muted">VORSCHAU</small>
              <div class="cedit-prev"><canvas width="160" height="256"></canvas></div>
              <input class="cedit-name" maxlength="24" placeholder="Name vom Cape" />
              <button class="btn-ghost cedit-pick">Anderes Foto</button>
              <button class="btn-ghost cedit-save">Speichern</button>
              <button class="btn-grad cedit-wear">Speichern &amp; tragen</button>
            </div>
          </div>
        </div>
        <input type="file" accept="image/png,image/jpeg,image/webp,image/gif" class="cedit-file" hidden />`;
      document.body.appendChild(m);
      wireEditor(m);
    }
    m.classList.add('open');
    if (!m._img) m.querySelector('.cedit-file').click();
  }

  function wireEditor(m) {
    const stage = m.querySelector('.cedit-stage'), img = stage.querySelector('img'), frame = stage.querySelector('.cedit-frame');
    const zoom = m.querySelector('.cedit-zoom'), pix = m.querySelector('.cedit-pix input'), prev = m.querySelector('.cedit-prev canvas');
    const file = m.querySelector('.cedit-file');
    const s = { x: 0, y: 0, k: 1, base: 1 };
    const close = () => m.classList.remove('open');
    m.querySelector('.cedit-x').onclick = close;
    m.onclick = e => { if (e.target === m) close(); };
    document.addEventListener('keydown', e => { if (e.key === 'Escape' && m.classList.contains('open')) close(); });
    m.querySelector('.cedit-pick').onclick = () => file.click();
    stage.querySelector('.cedit-empty').onclick = () => file.click();
    file.onchange = () => {
      const f = file.files[0]; if (!f) return;
      if (f.size > 25 * 1024 * 1024) { note('Das Foto ist zu groß (max. 25 MB)', true); return; }
      const rd = new FileReader();
      rd.onload = () => {
        const im = new Image();
        im.onload = () => {
          m._img = im; img.src = im.src; stage.classList.add('has');
          const fr = frame.getBoundingClientRect();
          s.base = Math.max(fr.width / im.width, fr.height / im.height); s.k = 1; zoom.value = 1; s.x = 0; s.y = 0;
          const nm = m.querySelector('.cedit-name'); if (!nm.value) nm.value = f.name.replace(/\.[^.]+$/, '').slice(0, 24);
          apply();
        };
        im.src = rd.result;
      };
      rd.readAsDataURL(f); file.value = '';
    };
    function apply() {
      if (!m._img) return;
      const sc = s.base * s.k;
      img.style.width = m._img.width * sc + 'px'; img.style.height = m._img.height * sc + 'px';
      img.style.transform = `translate(calc(-50% + ${s.x}px), calc(-50% + ${s.y}px))`;
      cancelAnimationFrame(apply.raf); apply.raf = requestAnimationFrame(renderPreview);
    }
    // Ausschnitt -> Vorderseite (40×64 bzw. 10×16 im Pixel-Look)
    function front() {
      const fr = frame.getBoundingClientRect(), sr = stage.getBoundingClientRect(), sc = s.base * s.k;
      const cx = sr.width / 2 + s.x, cy = sr.height / 2 + s.y;               // Bildmitte in der Bühne
      const fx = fr.left - sr.left, fy = fr.top - sr.top;                    // Rahmen in der Bühne
      const ix = (fx - (cx - m._img.width * sc / 2)) / sc, iy = (fy - (cy - m._img.height * sc / 2)) / sc;
      const iw = fr.width / sc, ih = fr.height / sc;
      const lo = pix.checked;
      const c = document.createElement('canvas'); c.width = lo ? 10 : 160; c.height = lo ? 16 : 256;
      const g = c.getContext('2d'); g.imageSmoothingQuality = 'high';
      g.fillStyle = '#111'; g.fillRect(0, 0, c.width, c.height);
      g.drawImage(m._img, ix, iy, iw, ih, 0, 0, c.width, c.height);
      return c;
    }
    function renderPreview() { if (m._img) drawFront(prev, front()); }
    zoom.oninput = () => { s.k = +zoom.value; apply(); };
    pix.onchange = renderPreview;
    stage.addEventListener('wheel', e => { if (!m._img) return; e.preventDefault(); s.k = Math.min(4, Math.max(.2, s.k * (e.deltaY < 0 ? 1.08 : 1 / 1.08))); zoom.value = s.k; apply(); }, { passive: false });
    let drag = null;
    stage.addEventListener('pointerdown', e => { if (!m._img) return; drag = { x: e.clientX - s.x, y: e.clientY - s.y }; stage.setPointerCapture(e.pointerId); stage.classList.add('drag'); });
    stage.addEventListener('pointermove', e => { if (!drag) return; s.x = e.clientX - drag.x; s.y = e.clientY - drag.y; apply(); });
    stage.addEventListener('pointerup', () => { drag = null; stage.classList.remove('drag'); });
    async function save(andWear) {
      if (!m._img) { file.click(); return; }
      const name = m.querySelector('.cedit-name').value.trim() || 'Mein Cape';
      const tex = bestTexture(front(), pix.checked);
      const r = await soul.scapeSave(name, tex);
      if (!r?.ok) { note('Speichern fehlgeschlagen', true); return; }
      close(); st.tab = 'mine'; localStorage.setItem('soulsteal.capeTab', 'mine');
      if (andWear) {
        const w = await soul.scapeWear('my:' + r.id, tex);
        note(w.ok ? `${name} angelegt – im Spiel nach ca. 1 Minute sichtbar` : w.error, !w.ok);
      } else note(`${name} gespeichert`);
      m._img = null; stage.classList.remove('has'); img.removeAttribute('src'); m.querySelector('.cedit-name').value = '';
      prev.getContext('2d').clearRect(0, 0, prev.width, prev.height);
      load();
    }
    m.querySelector('.cedit-save').onclick = () => save(false);
    m.querySelector('.cedit-wear').onclick = () => save(true);
  }

  // Zugriff für die Navigation
  window.loadCapes = load;
  document.querySelector('[data-view="capes"]').addEventListener('click', load);
  window.SoulCapeDesigns = { DESIGNS, frontOf, textureFrom };
})();
