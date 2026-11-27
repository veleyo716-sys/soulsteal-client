// SoulSteal Client – Discord Rich Presence (ohne Zusatz-Pakete, direkt über Discords lokale Schnittstelle)
const net = require('net');

class DiscordRPC {
  constructor(clientId) {
    this.clientId = clientId;
    this.sock = null;
    this.ready = false;
    this.activity = null;
    this.buf = Buffer.alloc(0);
    if (clientId) this.connect(0);
    setInterval(() => { if (!this.sock && this.clientId) this.connect(0); }, 30000);
  }

  connect(i) {
    if (i > 9) return;
    const path = process.platform === 'win32' ? `\\\\?\\pipe\\discord-ipc-${i}` : `${process.env.XDG_RUNTIME_DIR || process.env.TMPDIR || '/tmp'}/discord-ipc-${i}`;
    const s = net.createConnection(path);
    s.once('connect', () => {
      this.sock = s;
      this.send(0, { v: 1, client_id: this.clientId });
    });
    s.on('data', d => this.onData(d));
    s.once('error', () => { s.destroy(); if (!this.sock) this.connect(i + 1); });
    s.once('close', () => { if (this.sock === s) { this.sock = null; this.ready = false; } });
  }

  send(op, data) {
    if (!this.sock) return;
    const json = Buffer.from(JSON.stringify(data));
    const head = Buffer.alloc(8);
    head.writeInt32LE(op, 0);
    head.writeInt32LE(json.length, 4);
    this.sock.write(Buffer.concat([head, json]));
  }

  onData(d) {
    this.buf = Buffer.concat([this.buf, d]);
    while (this.buf.length >= 8) {
      const len = this.buf.readInt32LE(4);
      if (this.buf.length < 8 + len) break;
      let msg = {};
      try { msg = JSON.parse(this.buf.slice(8, 8 + len).toString()); } catch {}
      this.buf = this.buf.slice(8 + len);
      if (msg.evt === 'READY') { this.ready = true; if (this.activity) this.push(); }
    }
  }

  set(activity) {
    this.activity = activity;
    if (this.ready) this.push();
  }

  push() {
    this.send(1, { cmd: 'SET_ACTIVITY', args: { pid: process.pid, activity: this.activity }, nonce: String(Date.now()) + Math.random() });
  }
}

module.exports = { DiscordRPC };
