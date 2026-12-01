// Aufsteigende Seelen-Partikel, die zur Maus gezogen werden
(() => {
  const c = document.getElementById('souls');
  const ctx = c.getContext('2d');
  let colors = window.soulColors || ['255,31,75', '176,38,255', '64,224,255'];
  // Vorgerenderte Glüh-Sprites: viel schneller als pro Partikel ein Verlauf pro Frame
  let sprites = [];
  function buildSprites() {
    sprites = colors.map(col => {
      const S = 64, cv = document.createElement('canvas'); cv.width = cv.height = S;
      const g = cv.getContext('2d'), gr = g.createRadialGradient(S / 2, S / 2, 0, S / 2, S / 2, S / 2);
      gr.addColorStop(0, `rgba(${col},1)`); gr.addColorStop(0.35, `rgba(${col},.45)`); gr.addColorStop(1, `rgba(${col},0)`);
      g.fillStyle = gr; g.fillRect(0, 0, S, S); return cv;
    });
  }
  buildSprites();
  addEventListener('soul-theme', () => { colors = window.soulColors || colors; buildSprites(); });
  let w, h, souls = [];
  const mouse = { x: -9999, y: -9999 };

  function resize() {
    w = c.width = innerWidth * devicePixelRatio;
    h = c.height = innerHeight * devicePixelRatio;
    c.style.width = innerWidth + 'px'; c.style.height = innerHeight + 'px';
  }
  function spawn(initial) {
    return {
      x: Math.random() * w,
      y: initial ? Math.random() * h : h + 20,
      r: (Math.random() * 2.2 + 0.6) * devicePixelRatio,
      vy: (Math.random() * 0.6 + 0.25) * devicePixelRatio,
      phase: Math.random() * Math.PI * 2,
      ci: (Math.random() * 3) | 0,
      life: Math.random() * 0.5 + 0.5
    };
  }
  resize();
  addEventListener('resize', resize);
  addEventListener('mousemove', e => { mouse.x = e.clientX * devicePixelRatio; mouse.y = e.clientY * devicePixelRatio; });
  for (let i = 0; i < 110; i++) souls.push(spawn(true));

  function frame(t) {
    ctx.clearRect(0, 0, w, h);
    ctx.globalCompositeOperation = 'lighter';
    for (const s of souls) {
      s.y -= s.vy;
      s.x += Math.sin(t / 1400 + s.phase) * 0.35 * devicePixelRatio;
      const dx = mouse.x - s.x, dy = mouse.y - s.y, d = Math.hypot(dx, dy);
      if (d < 180 * devicePixelRatio) { s.x += dx / d * 0.9; s.y += dy / d * 0.9; }
      if (s.y < -20) Object.assign(s, spawn(false));
      const a = Math.min(1, s.y / h + 0.15) * s.life;
      const R = s.r * 6;
      ctx.globalAlpha = Math.max(0, a);
      ctx.drawImage(sprites[s.ci % sprites.length], s.x - R, s.y - R, R * 2, R * 2);
    }
    ctx.globalAlpha = 1;
    requestAnimationFrame(frame);
  }
  requestAnimationFrame(frame);
})();
