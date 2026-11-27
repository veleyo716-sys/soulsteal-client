@echo off
title SoulSteal Client - App bauen
cd /d "%~dp0"
echo.
echo   ==== SOULSTEAL CLIENT - APP WIRD GEBAUT ====
echo   Das dauert beim ersten Mal ein paar Minuten.
echo.
where npm >nul 2>nul
if errorlevel 1 (
  echo Node.js fehlt. Bitte zuerst SoulSteal-Starten.bat ausfuehren.
  pause
  exit /b 1
)
if not exist node_modules call npm install
echo Bereite Icon-Werkzeug vor...
powershell -NoProfile -ExecutionPolicy Bypass -Command "$c = Join-Path $env:LOCALAPPDATA 'electron-builder\Cache\winCodeSign'; if ((Test-Path $c) -and -not (Test-Path (Join-Path $c 'winCodeSign-2.6.0'))) { $d = Get-ChildItem $c -Directory | Where-Object { Test-Path (Join-Path $_.FullName 'rcedit-x64.exe') } | Select-Object -First 1; if ($d) { Rename-Item $d.FullName 'winCodeSign-2.6.0'; Write-Host 'Icon-Werkzeug bereit' } }"
if exist dist rmdir /s /q dist
call npm run dist
if errorlevel 1 (
  echo.
  echo Zweiter Versuch ohne Icon-Einbettung...
  call npx electron-builder --win --publish never -c.win.signAndEditExecutable=false
)
for %%f in ("dist\*Setup*.exe") do (
  echo.
  echo Fertig! Starte Installer: %%~nxf
  start "" "%%f"
  goto :done
)
echo.
echo Installer wurde nicht gebaut - bitte Screenshot an Claude schicken.
pause
exit /b 1
:done
timeout /t 5 >nul
