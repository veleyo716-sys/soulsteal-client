// SoulSteal Themes – setzt die drei Hauptfarben (wird im <head> geladen, damit nichts aufblitzt)
(() => {
  const THEMES = {
    soul:    { name: 'Soul',     c: ['#ff1f4b', '#b026ff', '#40e0ff'] },
    galaxy:  { name: 'Galaxy',   c: ['#ff3cdc', '#8c3cff', '#5a78ff'] },
    ocean:   { name: 'Ocean',    c: ['#0099ff', '#405aff', '#00ffc8'] },
    toxic:   { name: 'Toxic',    c: ['#b6ff3c', '#00c878', '#e6ff50'] },
    sunset:  { name: 'Sunset',   c: ['#ff2878', '#ff7828', '#ffd250'] },
    blood:   { name: 'Blood',    c: ['#ff1e28', '#a00028', '#ff785a'] },
    frost:   { name: 'Frost',    c: ['#8cc8ff', '#788cff', '#dcfaff'] },
    gold:    { name: 'Gold',     c: ['#ffbe28', '#ff7800', '#fff0a0'] },
    sakura:  { name: 'Sakura',   c: ['#ff7eb6', '#c77dff', '#ffd6e8'] },
    matrix:  { name: 'Matrix',   c: ['#00ff66', '#00a844', '#a8ffcc'] }
  };
  const KEY = 'soulsteal.theme';
  const hexRgb = h => { const n = parseInt(h.slice(1), 16); return [(n >> 16) & 255, (n >> 8) & 255, n & 255]; };

  function load() {
    try { return JSON.parse(localStorage.getItem(KEY)) || { id: 'soul' }; } catch { return { id: 'soul' }; }
  }
  function colors(t) {
    if (t.id === 'custom' && Array.isArray(t.c) && t.c.length === 3) return t.c;
    return (THEMES[t.id] || THEMES.soul).c;
  }
  function apply(t, animate) {
    const root = document.documentElement;
    const cs = colors(t);
    if (animate) {
      root.classList.add('theme-fade');
      clearTimeout(apply.tm); apply.tm = setTimeout(() => root.classList.remove('theme-fade'), 700);
    }
    cs.forEach((c, i) => root.style.setProperty('--c' + (i + 1), hexRgb(c).join(', ')));
    window.soulColors = cs.map(c => hexRgb(c).join(','));
    window.dispatchEvent(new CustomEvent('soul-theme', { detail: cs }));
  }
  function set(t) {
    try { localStorage.setItem(KEY, JSON.stringify(t)); } catch {}
    apply(t, true);
  }

  window.SoulTheme = { THEMES, get: load, set, colors };
  apply(load(), false);
})();
