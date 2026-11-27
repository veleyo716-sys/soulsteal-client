// SoulSteal Client – Microsoft → Xbox Live → Minecraft Login
const { BrowserWindow, safeStorage, session } = require('electron');
const fs = require('fs');
const path = require('path');

const SCOPE = 'XboxLive.signin offline_access';
const MS_AUTHORIZE = 'https://login.microsoftonline.com/consumers/oauth2/v2.0/authorize';
const MS_TOKEN = 'https://login.microsoftonline.com/consumers/oauth2/v2.0/token';

class AuthManager {
  constructor(dataDir, msConfig) {
    this.file = path.join(dataDir, 'account.dat');
    this.clientId = msConfig.clientId;
    this.redirectUri = msConfig.redirectUri;
    this.account = null;
  }

  // ---------- Speicher (verschlüsselt mit Windows-Benutzerkonto) ----------
  save() {
    if (!this.account) return;
    const json = JSON.stringify(this.account);
    const data = safeStorage.isEncryptionAvailable()
      ? safeStorage.encryptString(json)
      : Buffer.from(json, 'utf8');
    fs.writeFileSync(this.file, data);
  }

  load() {
    try {
      if (!fs.existsSync(this.file)) return null;
      const raw = fs.readFileSync(this.file);
      const json = safeStorage.isEncryptionAvailable()
        ? safeStorage.decryptString(raw)
        : raw.toString('utf8');
      this.account = JSON.parse(json);
      return this.account;
    } catch {
      return null;
    }
  }

  logout() {
    this.account = null;
    try { fs.unlinkSync(this.file); } catch {}
    // Microsoft-Cookies im Login-Fenster löschen, damit man ein anderes Konto wählen kann
    session.fromPartition('persist:soulsteal-login').clearStorageData().catch(() => {});
  }

  publicProfile() {
    if (!this.account) return null;
    return { name: this.account.name, uuid: this.account.uuid };
  }

  // ---------- Login-Fenster ----------
  openLoginWindow(parent) {
    if (!this.clientId || this.clientId.startsWith('DEINE-')) {
      return Promise.reject(new Error('Microsoft-Login ist noch nicht eingerichtet. Der Client braucht zuerst eine eigene App-ID von Microsoft (README Schritt 2).'));
    }
    const url = `${MS_AUTHORIZE}?client_id=${encodeURIComponent(this.clientId)}`
      + `&response_type=code&redirect_uri=${encodeURIComponent(this.redirectUri)}`
      + `&scope=${encodeURIComponent(SCOPE)}&prompt=select_account`;

    return new Promise((resolve, reject) => {
      const win = new BrowserWindow({
        width: 500, height: 680, parent, modal: true, autoHideMenuBar: true,
        title: 'Mit Microsoft anmelden', backgroundColor: '#0b0710',
        webPreferences: { partition: 'persist:soulsteal-login' }
      });
      let done = false;
      const check = (target) => {
        if (done || !target.startsWith(this.redirectUri)) return;
        done = true;
        const u = new URL(target);
        const code = u.searchParams.get('code');
        const err = u.searchParams.get('error_description') || u.searchParams.get('error');
        win.close();
        code ? resolve(code) : reject(new Error(err || 'Login abgebrochen'));
      };
      win.webContents.on('will-redirect', (_e, t) => check(t));
      win.webContents.on('will-navigate', (_e, t) => check(t));
      win.webContents.on('did-navigate', (_e, t) => check(t));
      win.on('closed', () => { if (!done) reject(new Error('Login-Fenster geschlossen')); });
      win.loadURL(url);
    });
  }

  async login(parent) {
    const code = await this.openLoginWindow(parent);
    const ms = await this.msToken({ grant_type: 'authorization_code', code });
    return this.finish(ms);
  }

  // Beim Start: Login still erneuern
  async refresh() {
    // Bis zu 3 Versuche, falls das Internet beim Start noch nicht da ist
    for (let i = 0; ; i++) {
      try { return await this.refreshOnce(); }
      catch (e) {
        if (e.fatal || i >= 2) throw e;
        await new Promise(r => setTimeout(r, 2000 * (i + 1)));
      }
    }
  }

  async refreshOnce() {
    if (!this.account?.msRefreshToken) { const e = new Error('Nicht eingeloggt'); e.fatal = true; throw e; }
    // Minecraft-Token ist ~24h gültig – nur erneuern wenn nötig
    if (this.account.mcExpires && Date.now() < this.account.mcExpires - 5 * 60 * 1000) {
      return this.account;
    }
    const ms = await this.msToken({ grant_type: 'refresh_token', refresh_token: this.account.msRefreshToken });
    return this.finish(ms);
  }

  // ---------- Token-Kette ----------
  async msToken(params) {
    const body = new URLSearchParams({
      client_id: this.clientId, redirect_uri: this.redirectUri, scope: SCOPE, ...params
    });
    const res = await fetch(MS_TOKEN, {
      method: 'POST', body,
      headers: { 'Content-Type': 'application/x-www-form-urlencoded' }
    });
    let j = {};
    try { j = await res.json(); } catch {}
    if (!res.ok) {
      const err = new Error('Microsoft: ' + (j.error_description || j.error || res.status));
      // Nur diese Fehler heißen wirklich "neu anmelden" – alles andere ist meist nur kurz
      if (['invalid_grant', 'interaction_required', 'consent_required', 'invalid_client', 'unauthorized_client'].includes(j.error)) err.fatal = true;
      throw err;
    }
    return j;
  }

  async finish(ms) {
    // 1) Xbox Live
    const xbl = await postJson('https://user.auth.xboxlive.com/user/authenticate', {
      Properties: { AuthMethod: 'RPS', SiteName: 'user.auth.xboxlive.com', RpsTicket: 'd=' + ms.access_token },
      RelyingParty: 'http://auth.xboxlive.com', TokenType: 'JWT'
    }, 'Xbox Live');
    const uhs = xbl.DisplayClaims.xui[0].uhs;

    // 2) XSTS
    const xsts = await postJson('https://xsts.auth.xboxlive.com/xsts/authorize', {
      Properties: { SandboxId: 'RETAIL', UserTokens: [xbl.Token] },
      RelyingParty: 'rp://api.minecraftservices.com/', TokenType: 'JWT'
    }, 'XSTS', xstsError);

    // 3) Minecraft
    const mc = await postJson('https://api.minecraftservices.com/authentication/login_with_xbox', {
      identityToken: `XBL3.0 x=${uhs};${xsts.Token}`
    }, 'Minecraft', (status, j) => {
      if (status === 403) return 'Minecraft hat die App noch nicht freigeschaltet. Du musst deine Azure-App bei Mojang freischalten lassen (README Schritt 2c).';
      return null;
    });

    // 4) Profil (prüft auch ob das Spiel gekauft ist)
    const pr = await fetch('https://api.minecraftservices.com/minecraft/profile', {
      headers: { Authorization: 'Bearer ' + mc.access_token }
    });
    if (pr.status === 404) throw new Error('Dieses Konto besitzt Minecraft Java Edition nicht.');
    if (!pr.ok) throw new Error('Profil konnte nicht geladen werden (' + pr.status + ')');
    const profile = await pr.json();

    this.account = {
      name: profile.name,
      uuid: profile.id,
      mcToken: mc.access_token,
      mcExpires: Date.now() + (mc.expires_in || 86400) * 1000,
      msRefreshToken: ms.refresh_token || this.account?.msRefreshToken,
      xuid: null
    };
    this.save();
    return this.account;
  }

  // Für minecraft-launcher-core
  mclcAuth() {
    const a = this.account;
    return {
      access_token: a.mcToken,
      client_token: a.uuid,
      uuid: a.uuid,
      name: a.name,
      user_properties: '{}',
      meta: { type: 'msa', demo: false }
    };
  }
}

async function postJson(url, data, label, errFn) {
  const res = await fetch(url, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', Accept: 'application/json' },
    body: JSON.stringify(data)
  });
  let j = {};
  try { j = await res.json(); } catch {}
  if (!res.ok) {
    const custom = errFn && errFn(res.status, j);
    throw new Error(custom || `${label}-Login fehlgeschlagen (${res.status})`);
  }
  return j;
}

function xstsError(_status, j) {
  const codes = {
    2148916233: 'Dieses Microsoft-Konto hat kein Xbox-Profil. Einmal auf xbox.com anmelden und Profil erstellen.',
    2148916235: 'Xbox Live ist in deinem Land nicht verfügbar.',
    2148916236: 'Konto braucht eine Altersverifizierung (Xbox-Seite).',
    2148916237: 'Konto braucht eine Altersverifizierung (Xbox-Seite).',
    2148916238: 'Kinderkonto: Ein Erwachsener muss das Konto zu einer Microsoft-Familie hinzufügen.'
  };
  return codes[j.XErr] || null;
}

module.exports = { AuthManager };
