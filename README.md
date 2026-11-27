# SoulSteal Client

Dein eigener Minecraft-Launcher: Microsoft-Login, über 25 Mods automatisch, Fabric, Java wird automatisch geladen, Owner-Panel und automatische Updates für alle Spieler.

---

## 1. Zum ersten Mal starten (auf deinem PC)

1. **Node.js** installieren: https://nodejs.org → die "LTS"-Version.
2. Den Ordner `soulsteal-client` entpacken, z. B. nach `C:\SoulSteal\soulsteal-client`.
3. Im Ordner oben in die Adressleiste `cmd` tippen → Enter. Dann:
   ```
   npm install
   npm start
   ```
4. Der Launcher geht auf. 🎉 (Login klappt erst nach Schritt 2.)

---

## 2. Microsoft-Login freischalten (einmalig, wichtig!)

Minecraft lässt nur Launcher rein, die von Mojang freigeschaltet wurden. Das ist bei jedem eigenen Client so.

**a) Azure-App erstellen**
1. https://portal.azure.com → mit deinem Microsoft-Konto anmelden.
2. Oben suchen: **App-Registrierungen** → **Neue Registrierung**.
3. Name: `SoulSteal Client`
   Kontotypen: **"Nur persönliche Microsoft-Konten"**
   Umleitungs-URI: Plattform **"Öffentlicher Client/nativ (mobil & Desktop)"** →
   `https://login.microsoftonline.com/common/oauth2/nativeclient`
4. Auf **Registrieren** klicken. Danach unter **Authentifizierung** → "Öffentliche Clientflows zulassen" → **Ja** → Speichern.
5. Kopiere die **Anwendungs-ID (Client-ID)**.

**b) In den Client eintragen**
Öffne `config/soulsteal.config.json` und ersetze `DEINE-AZURE-CLIENT-ID` durch deine Client-ID.

**c) Bei Mojang freischalten lassen**
1. Starte den Launcher und versuch einmal, dich anzumelden. Ein Fehler ist normal: Microsoft muss die App erst einmal "sehen".
2. Füll das Formular aus: https://aka.ms/mce-reviewappid (Client-ID + Tenant-ID findest du auf der Übersichtsseite deiner Azure-App).
3. Warten, bis Mojang dich freischaltet. Das kann ein paar Tage dauern. Danach klappt der Login für alle Spieler.

> Wenn du unter 18 bist, frag am besten deine Eltern, ob sie dir bei Azure helfen, denn dort muss man den Nutzungsbedingungen zustimmen.

---

## 3. Auf GitHub hochladen und dich als Owner eintragen

1. Konto auf https://github.com erstellen (falls noch keins da ist).
2. Neues Repository namens **`soulsteal-client`** erstellen (öffentlich).
3. Den ganzen Ordner hochladen (ohne `node_modules`!). Am einfachsten mit **GitHub Desktop**.
4. Ersetze `veleyo716-sys` durch deinen GitHub-Namen in:
   - `package.json` (bei `"publish"`)
   - `config/soulsteal.config.json` (bei `github.user` und `modpackUrl`)
5. Owner ist bereits **Ve4leyo_** (`"owner"` in `config/soulsteal.config.json`). Wenn du dich mit diesem Minecraft-Account anmeldest, bekommst du das goldene **OWNER**-Badge und das **Owner Panel** 👑.
   Staff hinzufügen: `"staff": ["Freund1", "Freund2"]`

---

## 4. Updates für alle Spieler

### Mods und News ändern (ohne neue Version)
Bearbeite `modpack/modpack.json` auf GitHub (oder klick im Owner Panel auf **"Mods & News bearbeiten"**).
Alle Launcher laden die Datei bei jedem Start neu, also hat jeder sofort die neuen Mods.

- Neue Mod von Modrinth hinzufügen: den Namen aus der Modrinth-URL nehmen (`modrinth.com/mod/`**`sodium`**):
  ```json
  { "slug": "sodium", "name": "Sodium", "category": "Performance" }
  ```
- Eigene Mod (z. B. **Veleyos Customizer**): Lade die .jar bei einem GitHub-Release hoch, kopiere den Download-Link und trag ihn bei `extraMods` → `"url"` ein.
- Texturepack: genauso bei `resourcePacks`.
- News: einfach einen neuen Eintrag oben bei `"news"` hinzufügen.

### Neue Launcher-Version (Design, Funktionen)
1. In `package.json` die `"version"` erhöhen, z. B. `1.0.0` → `1.0.1`.
2. Hochladen, dann ein Release mit Tag `v1.0.1` erstellen (GitHub → Releases → "Draft a new release").
3. GitHub baut automatisch die `SoulSteal Client Setup.exe` (siehe `.github/workflows/release.yml`).
4. Alle Spieler bekommen oben im Launcher **"Update installieren ↻"**. Fertig.

**Für deine Spieler:** Sie laden einmal die `Setup.exe` von deiner GitHub-Releases-Seite herunter. Danach updatet sich alles von selbst.

---

## Was der Client kann

- 🔐 Microsoft-Login (Token wird verschlüsselt gespeichert, Auto-Login beim nächsten Start)
- ☕ Lädt automatisch die richtige Java-Version
- 🧵 Installiert Fabric automatisch
- 📦 Über 25 Mods von Modrinth inkl. Abhängigkeiten. Jede Mod kann man ein- oder ausschalten.
- 🧩 Eigene .jar-Dateien im Mod-Ordner bleiben erhalten
- 🗂️ Profile für 26.2 und 26.3 mit getrennten Welten und Einstellungen
- 👑 Owner- und Staff-Ränge, Owner Panel
- ✨ Seelen-Partikel, Glitch-Logo, Seelen-Laternen-Icon, rahmenloses Fenster
- 🔄 Auto-Update über GitHub Releases

Alle Spieldaten liegen in `%APPDATA%\.soulsteal`.
