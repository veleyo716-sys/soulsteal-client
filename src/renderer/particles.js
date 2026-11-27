// Aufsteigende Seelen-Partikel, die zur Maus gezogen werden
(() => {
  const c = document.getElementById('souls');
  const ctx = c.getContext('2d');
  const colors = ['255,31,75', '176,38,255', '64,224,255'];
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
      col: colors[(Math.random() * colors.length) | 0],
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
      const g = ctx.createRadialGradient(s.x, s.y, 0, s.x, s.y, s.r * 6);
      g.addColorStop(0, `rgba(${s.col},${a})`);
      g.addColorStop(1, `rgba(${s.col},0)`);
      ctx.fillStyle = g;
      ctx.beginPath(); ctx.arc(s.x, s.y, s.r * 6, 0, Math.PI * 2); ctx.fill();
    }
    requestAnimationFrame(frame);
  }
  requestAnimationFrame(frame);
})();
