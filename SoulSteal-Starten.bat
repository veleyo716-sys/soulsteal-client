@echo off
title SoulSteal Client - Setup
cd /d "%~dp0"
echo.
echo   ==== SOULSTEAL CLIENT ====
echo.
where npm >nul 2>nul
if errorlevel 1 (
  echo Node.js fehlt - wird jetzt installiert...
  winget install -e --id OpenJS.NodeJS.LTS --accept-source-agreements --accept-package-agreements
  set "PATH=%PATH%;C:\Program Files\nodejs"
)
where npm >nul 2>nul
if errorlevel 1 (
  echo.
  echo Node.js konnte nicht automatisch installiert werden.
  echo Bitte installiere es von https://nodejs.org und starte diese Datei nochmal.
  pause
  exit /b 1
)
if not exist node_modules (
  echo Installiere SoulSteal Client - das dauert beim ersten Mal 1-3 Minuten...
  call npm install
  if errorlevel 1 (
    echo Installation fehlgeschlagen.
    pause
    exit /b 1
  )
)
if not exist node_modules\electron\dist\electron.exe (
  echo Lade Electron herunter...
  call node node_modules\electron\install.js
)
if not exist node_modules\electron\dist\electron.exe (
  echo Entpacke Electron mit Windows...
  powershell -NoProfile -ExecutionPolicy Bypass -Command "$z = Get-ChildItem -Path $env:LOCALAPPDATA\electron\Cache -Recurse -Filter 'electron-v*-win32-x64.zip' | Sort-Object LastWriteTime -Descending | Select-Object -First 1; if (-not $z) { Write-Host 'Electron-Download nicht gefunden'; exit 1 }; Expand-Archive -Path $z.FullName -DestinationPath 'node_modules\electron\dist' -Force; Set-Content -Path 'node_modules\electron\path.txt' -Value 'electron.exe' -NoNewline"
)
echo Starte SoulSteal Client...
call npm start
if errorlevel 1 pause
