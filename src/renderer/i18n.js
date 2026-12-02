// SoulSteal Client – Übersetzungen (Deutsch ist die Grundsprache)
(() => {
  const EN = {
    'Willkommen zurück,': 'Welcome back,', 'Deine Profile': 'Your profiles', 'Alle anzeigen →': 'View all →',
    'Neues Profil': 'New profile', 'Erstellen': 'Create', 'Eigenes Profil': 'Custom profile', 'Profil löschen': 'Delete profile',
    'Mit Microsoft anmelden': 'Sign in with Microsoft',
    'Du brauchst ein Microsoft-Konto mit Minecraft Java Edition.': 'You need a Microsoft account that owns Minecraft Java Edition.',
    'Profil': 'Profile', 'SPIELEN': 'PLAY', 'LÄUFT': 'RUNNING', 'LÄDT…': 'LOADING…', 'Bereit': 'Ready',
    'Mod suchen…': 'Search mods…', 'Mod-Ordner öffnen': 'Open mods folder',
    'Alle Mods werden beim Start automatisch geladen und aktuell gehalten. Eigene .jar-Dateien im Mod-Ordner bleiben erhalten.':
      'All mods are downloaded and kept up to date automatically on launch. Your own .jar files in the mods folder are kept.',
    'Mod-Browser': 'Mod Browser', 'Mods auf Modrinth suchen…': 'Search mods on Modrinth…', 'Suchen': 'Search', 'Mehr laden': 'Load more',
    'Alle Fabric-Mods von Modrinth, passend zu deinem Profil. Ein Klick installiert die Mod inkl. Abhängigkeiten. CurseForge kommt später.':
      'All Fabric mods from Modrinth that fit your profile. One click installs the mod including its dependencies. CurseForge is coming later.',
    'Einstellungen': 'Settings', 'Sprache': 'Language',
    'Microsoft möchte, dass du dich kurz neu anmeldest. Tipp: Bei „Angemeldet bleiben?“ auf „Ja“ klicken – dann passiert das nicht mehr.': 'Microsoft wants you to sign in again quickly. Tip: choose “Yes” at “Stay signed in?” – then this won\'t happen again.',
    '📷 Cape aus Foto': '📷 Cape from photo', '✦ SoulSteal Capes': '✦ SoulSteal Capes', 'Meine Capes': 'My Capes', '★ Favoriten': '★ Favorites',
    'Neues Cape': 'New cape', 'Aus einem Foto': 'From a photo', 'Eigenes Cape': 'Custom cape', 'Cape aus Foto': 'Cape from photo',
    'Foto auswählen': 'Choose photo', 'Anderes Foto': 'Other photo', 'Speichern': 'Save', 'Speichern & tragen': 'Save & wear', 'VORSCHAU': 'PREVIEW',
    'Eigene SoulSteal-Capes – jeder mit dem SoulSteal Client sieht sie im Spiel. Klick zum Tragen, ★ zum Merken.': 'SoulSteal capes – everyone using SoulSteal Client sees them in game. Click to wear, ★ to save.',
    'Deine eigenen Capes aus Fotos. Sichtbar für alle SoulSteal-Spieler.': 'Your own capes made from photos. Visible to all SoulSteal players.',
    'Deine gemerkten Capes.': 'Your favorite capes.',
    'Such dir die Farben vom Launcher aus – wirkt sofort.': 'Pick the launcher colors – applies instantly.', 'Eigene Farben': 'Custom colors', 'Zurücksetzen': 'Reset', 'Doppelklick: Ordner öffnen': 'Double-click: open folder',
    'Arbeitsspeicher (RAM)': 'Memory (RAM)', 'Mehr ist nicht immer besser – 4–6 GB sind ideal.': 'More is not always better – 4–6 GB is ideal.',
    'Launcher beim Spielen verstecken': 'Hide launcher while playing',
    'Extra JVM-Argumente': 'Extra JVM arguments', 'Nur wenn du weißt, was du tust.': 'Only if you know what you are doing.',
    'Spielordner': 'Game folder', 'Öffnen': 'Open',
    'Du bist der Owner vom SoulSteal Client. Alles, was du hier änderst, bekommen alle Spieler automatisch beim nächsten Start.':
      'You are the owner of SoulSteal Client. Everything you change here reaches all players automatically on their next launch.',
    'Mods & News bearbeiten': 'Edit mods & news',
    'modpack.json auf GitHub – Mods hinzufügen, News posten. Gilt sofort für alle.': 'modpack.json on GitHub – add mods, post news. Applies to everyone right away.',
    'Neues Launcher-Update': 'New launcher update',
    'Release auf GitHub – alle Launcher updaten sich automatisch.': 'Release on GitHub – every launcher updates itself automatically.',
    'Owner & Staff ändern': 'Change owner & staff',
    'soulsteal.config.json – Owner-Name und Staff-Liste.': 'soulsteal.config.json – owner name and staff list.',
    'GitHub-Repo öffnen': 'Open GitHub repo', 'Den kompletten Code von deinem Client.': 'The complete code of your client.',
    'Modpack-Quelle': 'Modpack source', 'Daten-Ordner': 'Data folder',
    'Minimieren': 'Minimize', 'Maximieren': 'Maximize', 'Schließen': 'Close', 'Spielen': 'Play', 'Abmelden': 'Sign out',
    'Pflicht': 'Required', 'Kommt bald': 'Coming soon', 'SoulSteal Exklusiv': 'SoulSteal exclusive',
    'Grafik': 'Graphics', 'Karten': 'Maps', 'Sonstiges': 'Other',
    'Noch keine News.': 'No news yet.', 'Lädt…': 'Loading…', 'Nichts gefunden.': 'Nothing found.',
    'Installiert ✓': 'Installed ✓', 'Installieren': 'Install', 'Klicken zum Entfernen': 'Click to remove',
    'online': 'online', 'cache': 'cache', 'eingebaut': 'built-in',
    'Prüfe Java…': 'Checking Java…', 'Installiere Fabric…': 'Installing Fabric…', 'Lade Minecraft-Dateien…': 'Downloading Minecraft files…',
    'Minecraft läuft!': 'Minecraft is running!', 'Starte Minecraft…': 'Starting Minecraft…', 'Fehler': 'Error',
    'Bitte zuerst anmelden.': 'Please sign in first.', 'Minecraft läuft bereits.': 'Minecraft is already running.',
    'Sitzung abgelaufen – bitte neu anmelden.': 'Session expired – please sign in again.',
    'Minecraft hat die App noch nicht freigeschaltet. Du musst deine Azure-App bei Mojang freischalten lassen (README Schritt 2c).':
      'Minecraft has not approved this app yet. Your Azure app needs to be approved by Mojang (README step 2c).',
    'Microsoft-Login ist noch nicht eingerichtet. Der Client braucht zuerst eine eigene App-ID von Microsoft (README Schritt 2).':
      'Microsoft login is not set up yet. The client first needs its own app ID from Microsoft (README step 2).',
    'Dieses Konto besitzt Minecraft Java Edition nicht.': 'This account does not own Minecraft Java Edition.',
    'Login-Fenster geschlossen': 'Login window closed', 'Login abgebrochen': 'Login cancelled',
    'Profile': 'Profiles', '+ Profil erstellen': '+ Create profile', 'Name': 'Name', 'z. B. PvP, Survival, Tuffi…': 'e.g. PvP, Survival, Tuffi…',
    'Minecraft-Version': 'Minecraft version', 'Alle SoulSteal-Mods': 'All SoulSteal mods', 'Leer (nur Fabric API)': 'Empty (Fabric API only)',
    'Abbrechen': 'Cancel', 'Erstellen': 'Create', 'EIGENES': 'CUSTOM', '▶ Spielen': '▶ Play', 'Löschen': 'Delete', 'Sicher?': 'Sure?',
    'Profil gelöscht': 'Profile deleted', 'Gib deinem Profil einen Namen.': 'Give your profile a name.',
    'Aktuellen Skin importieren': 'Import current skin', 'Classic (breite Arme)': 'Classic (wide arms)', 'Slim (dünne Arme)': 'Slim (thin arms)',
    '+ Skin hinzufügen': '+ Add skin', 'Anwenden': 'Apply', 'AKTIV': 'ACTIVE', 'Klicken zum Wechseln': 'Click to switch', '…': '…',
    'Deine Skin-Sammlung. „Anwenden“ setzt den Skin direkt als deinen echten Minecraft-Skin – auf jedem Server sichtbar.':
      'Your skin collection. "Apply" sets the skin as your real Minecraft skin – visible on every server.',
    'Noch keine Skins. Klick auf „Aktuellen Skin importieren“ oder füge eine Skin-Datei (.png, 64×64) hinzu.':
      'No skins yet. Click "Import current skin" or add a skin file (.png, 64×64).',
    'Skin hinzugefügt': 'Skin added', 'Aktueller Skin importiert': 'Current skin imported',
    'Deine offiziellen Minecraft-Capes. Klick auf ein Cape, um es zu tragen – auf jedem Server sichtbar. Eigene SoulSteal-Capes kommen später.':
      'Your official Minecraft capes. Click a cape to wear it – visible on every server. Custom SoulSteal capes are coming later.',
    'Kein Cape': 'No cape', 'Aktiv': 'Active', 'Klicken zum Tragen': 'Click to wear', 'Cape ausziehen': 'Take off cape', 'Cape abgelegt': 'Cape removed',
    'Dein Konto hat noch keine offiziellen Capes. Die gibt es von Mojang, z. B. bei Minecraft-Events oder über Codes.':
      "Your account doesn't have any official capes yet. Mojang gives them out, e.g. at Minecraft events or via codes.",
    'Zu viele Skin-Wechsel – warte kurz und versuch es nochmal.': 'Too many skin changes – wait a moment and try again.',
    'Kein Skin im Konto gefunden.': 'No skin found on this account.',
    'Installierte Mods': 'Installed mods',
    'Discord-Status anzeigen': 'Show Discord status', 'Zeigt in Discord „Spielt SoulSteal Client“.': 'Shows "Playing SoulSteal Client" on Discord.',
    'Browse': 'Browse', 'Modpacks': 'Modpacks', 'Texturepacks': 'Resource packs', 'Shader': 'Shaders', 'Installieren in': 'Install to',
    '← Zurück': '← Back', '▶ SPIELEN': '▶ PLAY', 'Ordner öffnen': 'Open folder', 'Profil löschen': 'Delete profile',
    'Zuletzt gespielt': 'Last played', 'Spielzeit': 'Playtime', 'Speicher': 'Disk', 'INHALT': 'CONTENT', 'WELT': 'WORLD',
    'Mods': 'Mods', 'Welten': 'Worlds', 'Screenshots': 'Screenshots', 'Logs': 'Logs', 'Durchsuchen…': 'Search…',
    '📁 Ordner': '📁 Folder', '+ Texturepacks hinzufügen': '+ Add resource packs', '+ Shader hinzufügen': '+ Add shaders', '✕ Schließen': '✕ Close',
    '📁 Welten-Ordner': '📁 Worlds folder', '📁 Screenshot-Ordner': '📁 Screenshots folder', '📁 Logs-Ordner': '📁 Logs folder', '↻ Neu laden': '↻ Reload',
    'Noch nie': 'Never', 'Gerade eben': 'Just now', 'Gestern': 'Yesterday', 'Ordner': 'Folder', 'Gelöscht': 'Deleted', 'Mod entfernt': 'Mod removed',
    'MODPACK': 'MODPACK', '✎ Eigenes Profil': '✎ Custom profile', '🏮 SoulSteal': '🏮 SoulSteal',
    'Noch keine Mods im Ordner.': 'No mods in the folder yet.', 'Noch keine Shader.': 'No shaders yet.', 'Noch keine Texturepacks.': 'No resource packs yet.',
    'Noch keine Welten – starte das Spiel und erstelle eine.': 'No worlds yet – start the game and create one.',
    'Noch keine Screenshots – im Spiel mit F2.': 'No screenshots yet – press F2 in game.',
    'Noch keine Logs – starte das Spiel einmal.': 'No logs yet – start the game once.',
    'Entfernen kannst du auf der Profilseite.': 'You can remove it on the profile page.',
    'Aktivieren im Spiel unter Optionen → Ressourcenpakete.': 'Enable in game under Options → Resource Packs.',
    'Shader brauchen die Mod Iris – in SoulSteal-Profilen ist sie schon drin. Im Spiel: Optionen → Grafik → Shader-Pakete.':
      'Shaders need the Iris mod – it is already included in SoulSteal profiles. In game: Options → Video Settings → Shader Packs.',
    'Kommt bald – braucht einen CurseForge-API-Schlüssel': 'Coming soon – needs a CurseForge API key',
    'Dieses Modpack gibt es nicht für Fabric.': 'This modpack is not available for Fabric.', 'Nur Fabric-Modpacks werden unterstützt.': 'Only Fabric modpacks are supported.',
    'Lädt Modpack…': 'Downloading modpack…',
    'CurseForge ist nicht eingerichtet': 'CurseForge is not set up', 'CurseForge hat den API-Schlüssel abgelehnt.': 'CurseForge rejected the API key.',
    'Keine Datei für dieses Modpack gefunden.': 'No file found for this modpack.', 'Ungültiges Modpack': 'Invalid modpack', '+ Mods hinzufügen': '+ Add mods', 'Selbst hinzugefügt': 'Added by you', 'Entfernen': 'Remove',
    'Das ist kein Minecraft-Skin (muss 64×64 oder 64×32 Pixel groß sein).': "That's not a Minecraft skin (must be 64×64 or 64×32 pixels)."
  };
  const RULES = [
    [/^Neueste Version · v(.+)$/, 'Latest version · v$1'],
    [/^Willkommen, (.+)!$/, 'Welcome, $1!'],
    [/^von (.+) · (.+) Mio Downloads$/, 'by $1 · $2M downloads'],
    [/^von (.+) · (.+) Downloads$/, 'by $1 · $2 downloads'],
    [/^(.+) entfernt$/, '$1 removed'],
    [/^(.+) installiert \((\d+) Datei(en)?\)$/, '$1 installed ($2 file(s))'],
    [/^(\d+) Mod\(s\) gibt's noch nicht für diese Version – übersprungen\.$/, "$1 mod(s) aren't available for this version yet – skipped."],
    [/^Update lädt… (\d+)%$/, 'Downloading update… $1%'],
    [/^Update (.+) gefunden$/, 'Update $1 found'],
    [/^Update (.+) installieren ↻$/, 'Install update $1 ↻'],
    [/^Fehler: (.*)$/, 'Error: $1'],
    [/^Lade Java (\d+) herunter…$/, 'Downloading Java $1…'],
    [/^Entpacke Java (\d+)…$/, 'Extracting Java $1…'],
    [/^Suche Mods… \((.+)\)$/, 'Finding mods… ($1)'],
    [/^Mods laden (\d+)\/(\d+): (.+)$/, 'Downloading mods $1/$2: $3'],
    [/^Lade Texturepack (.+)$/, 'Downloading resource pack $1'],
    [/^Minecraft beendet \(Code (.+)\)$/, 'Minecraft closed (code $1)'],
    [/^Abhängigkeit von (.+)$/, 'Dependency of $1'],
    [/^(.+) auf (Modrinth|CurseForge) suchen…$/, 'Search $1 on $2…'],
    [/^Modpack „(.+)“ installiert – (\d+) Datei\(en\) erlaubt der Ersteller nicht, die fehlen$/, 'Modpack "$1" installed – $2 file(s) are missing because the creator does not allow third-party downloads'],
    [/^Der Ersteller von „(.+)“ erlaubt keine Downloads in anderen Launchern\. Lade es direkt auf curseforge\.com herunter\.$/, 'The creator of "$1" does not allow downloads in other launchers. Download it directly on curseforge.com.'],
    [/^CurseForge-Fehler \((\d+)\)$/, 'CurseForge error ($1)'],
    [/^Vor (\d+) Min$/, '$1 min ago'], [/^Vor (\d+) Std$/, '$1 h ago'], [/^Vor (\d+) Tagen$/, '$1 days ago'],
    [/^(\d+) Std (\d+) Min$/, '$1 h $2 min'], [/^(\d+) Min$/, '$1 min'],
    [/^Modpack „(.+)“ installiert – neues Profil erstellt$/, 'Modpack "$1" installed – new profile created'],
    [/^(.+) installiert$/, '$1 installed'],
    [/^🎮 (.+)$/, '🎮 $1'], [/^📦 Modpack (.*)$/, '📦 Modpack $1'],
    [/^(.+) · Fabric$/, '$1 · Fabric'],
    [/^(.+) · Fabric · (\d+) Mods$/, '$1 · Fabric · $2 mods'],
    [/^Profil „(.+)“ erstellt$/, 'Profile "$1" created'],
    [/^Skin „(.+)“ ist jetzt aktiv$/, 'Skin "$1" is now active'],
    [/^(.+)-Cape angelegt$/, '$1 cape equipped'],
    [/^Skin konnte nicht gesetzt werden \((\d+)\)$/, 'Skin could not be set ($1)'],
    [/^Cape konnte nicht geändert werden \((\d+)\)$/, 'Cape could not be changed ($1)'],
    [/^(.+) gibt es nicht für (.+)\.$/, '$1 is not available for $2.']
  ];

  let lang = 'de';
  const tr = s => {
    if (lang !== 'en' || !s) return s;
    const k = s.trim();
    if (!k) return s;
    let out = EN[k];
    if (out === undefined) {
      for (const [re, rep] of RULES) if (re.test(k)) { out = k.replace(re, rep); break; }
    }
    return out === undefined ? s : s.replace(k, out);
  };

  function apply(node) {
    const walker = document.createTreeWalker(node, NodeFilter.SHOW_TEXT);
    const texts = [];
    if (node.nodeType === 3) texts.push(node);
    while (walker.nextNode()) texts.push(walker.currentNode);
    for (const t of texts) {
      if (t.parentElement && /^(SCRIPT|STYLE|PRE)$/.test(t.parentElement.tagName)) continue;
      if (t.__de === undefined || (t.nodeValue !== t.__en)) t.__de = t.nodeValue;
      const v = tr(t.__de);
      t.__en = v;
      if (t.nodeValue !== v) t.nodeValue = v;
    }
    const els = node.nodeType === 1 ? [node, ...node.querySelectorAll('[placeholder],[title]')] : [];
    for (const el of els) {
      for (const a of ['placeholder', 'title']) {
        if (!el.hasAttribute || !el.hasAttribute(a)) continue;
        const key = '__de_' + a;
        if (el[key] === undefined || el.getAttribute(a) !== el['__en_' + a]) el[key] = el.getAttribute(a);
        const v = tr(el[key]);
        el['__en_' + a] = v;
        if (el.getAttribute(a) !== v) el.setAttribute(a, v);
      }
    }
  }

  new MutationObserver(muts => {
    for (const m of muts) m.addedNodes.forEach(n => (n.nodeType === 1 || n.nodeType === 3) && apply(n));
  }).observe(document.documentElement, { childList: true, subtree: true });

  window.setLang = l => {
    lang = l === 'en' ? 'en' : 'de';
    document.documentElement.lang = lang;
    apply(document.body);
  };
})();
