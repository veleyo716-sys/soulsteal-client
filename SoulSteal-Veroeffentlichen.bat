@echo off
chcp 65001 >nul
title SoulSteal Client - Veroeffentlichen
cd /d "%~dp0"
echo.
echo   ==== SOULSTEAL CLIENT - NEUE VERSION VEROEFFENTLICHEN ====
echo.
if exist "%ProgramFiles%\Git\cmd\git.exe" set "PATH=%PATH%;%ProgramFiles%\Git\cmd"
if exist "%LocalAppData%\Programs\Git\cmd\git.exe" set "PATH=%PATH%;%LocalAppData%\Programs\Git\cmd"
where git >nul 2>nul
if errorlevel 1 (
  echo Git fehlt - wird jetzt installiert...
  winget install -e --id Git.Git --accept-source-agreements --accept-package-agreements
  set "PATH=%PATH%;C:\Program Files\Git\cmd;%LocalAppData%\Programs\Git\cmd"
)
where git >nul 2>nul
if errorlevel 1 (
  echo Git konnte nicht installiert werden. Bitte von https://git-scm.com installieren.
  pause
  exit /b 1
)
if not exist .git (
  echo Verbinde mit GitHub...
  git init -b main
  git remote add origin https://github.com/veleyo716-sys/soulsteal-client.git
  git fetch origin main
  git reset --soft origin/main
)
git config user.name >nul 2>nul || git config user.name "veleyo716-sys"
git config user.email >nul 2>nul || git config user.email "veleyo716-sys@users.noreply.github.com"
for /f "delims=" %%v in ('node -p "require('./package.json').version"') do set VER=%%v
echo Version: %VER%
git add -A
git commit -m "SoulSteal Client %VER%" >nul 2>nul
echo Lade Code auf GitHub hoch (beim ersten Mal oeffnet sich ein GitHub-Login)...
git push origin main
if errorlevel 1 (
  git pull --rebase origin main
  git push origin main
  if errorlevel 1 (
    echo Hochladen fehlgeschlagen - Screenshot an Claude schicken.
    pause
    exit /b 1
  )
)
git rev-parse "v%VER%" >nul 2>nul
if not errorlevel 1 (
  echo.
  echo Version %VER% gibt es schon. Code ist hochgeladen, aber kein neuer Release.
  echo Fuer ein Update die Version in package.json erhoehen.
  pause
  exit /b 0
)
git tag "v%VER%"
git push origin "v%VER%"
echo.
echo Fertig! GitHub baut jetzt Version %VER% (ca. 2-5 Minuten).
echo Danach bekommen alle Spieler das Update automatisch.
start "" "https://github.com/veleyo716-sys/soulsteal-client/actions"
pause
