$NoAutostart = $args -contains '-NoAutostart'
$NoLaunch = $args -contains '-NoLaunch'
$ErrorActionPreference = 'Stop'

$RepoRaw = 'https://raw.githubusercontent.com/alexch91-web/VidaaTorrServ/main/desktop'
$InstallDir = Join-Path $env:LOCALAPPDATA 'VIDAA-DV-Server'
$SrcDir = if ($MyInvocation.MyCommand.Path) { Split-Path -Parent $MyInvocation.MyCommand.Path } else { '' }
Write-Host "=== VidaaTorrServ: Windows Installer ===" -ForegroundColor Cyan

# 1. Auto-install Node.js via winget if missing
$node = Get-Command node -ErrorAction SilentlyContinue
if (-not $node) {
    Write-Host "Node.js not found. Installing via winget..." -ForegroundColor Yellow
    winget install --id OpenJS.NodeJS.LTS --accept-source-agreements --accept-package-agreements
    $env:Path = [System.Environment]::GetEnvironmentVariable('Path', 'Machine') + ';' + [System.Environment]::GetEnvironmentVariable('Path', 'User')
    $node = Get-Command node -ErrorAction Stop
}
$nodeExe = $node.Source

# 2. Copy local files or download from GitHub
New-Item -ItemType Directory -Force $InstallDir | Out-Null
foreach ($f in @('vidaa-dv-server.js', 'ui.html', 'qr_donate.png', 'qr_donate_intl.png', 'logo.png', 'logo.ico')) {
    $dst = Join-Path $InstallDir $f
    $local = if ($SrcDir) { Join-Path $SrcDir $f } else { '' }
    if ($local -and (Test-Path $local)) {
        Copy-Item $local $dst -Force
    } else {
        Invoke-WebRequest -UseBasicParsing -Uri "$RepoRaw/$f" -OutFile $dst
    }
}

# 3. Create silent VBS launcher (GUI without black console window)
$vbsGui = Join-Path $InstallDir 'launch-gui.vbs'
$scriptPath = Join-Path $InstallDir 'vidaa-dv-server.js'
"Set ws = CreateObject(""WScript.Shell"")`r`nws.Run """"""$nodeExe"""" """"$scriptPath"""" --gui"", 0, False`r`n" | Set-Content $vbsGui -Encoding ASCII

# 4. Create Desktop & Start Menu shortcuts
$ws = New-Object -ComObject WScript.Shell
$desktopLnk = Join-Path ([Environment]::GetFolderPath('Desktop')) 'VidaaTorrServ.lnk'
$startMenuLnk = Join-Path $env:APPDATA 'Microsoft\Windows\Start Menu\Programs\VidaaTorrServ.lnk'
foreach ($lnkPath in @($desktopLnk, $startMenuLnk)) {
    $sc = $ws.CreateShortcut($lnkPath)
    $sc.TargetPath = 'wscript.exe'
    $sc.Arguments = "`"$vbsGui`""
    $sc.WorkingDirectory = $InstallDir
    $sc.IconLocation = "$InstallDir\logo.ico,0"
    $sc.Description = 'VidaaTorrServ (TorrServer + Dolby Vision Proxy)'
    $sc.Save()
}
Write-Host "Shortcuts created: Desktop & Start Menu" -ForegroundColor Green

# 5. Configure Autostart
if (-not $NoAutostart) {
    & $nodeExe $scriptPath --autostart on
    Write-Host "Windows Autostart: ON (toggle anytime in Settings)" -ForegroundColor Green
}

# 6. Create uninstaller and register in Windows "Apps & Features" (HKCU, no admin required)
$uninstallScript = Join-Path $InstallDir 'uninstall.ps1'
@'
$ErrorActionPreference = 'SilentlyContinue'
$InstallDir = Join-Path $env:LOCALAPPDATA 'VIDAA-DV-Server'
Get-NetTCPConnection -LocalPort 8090,8091 | Select-Object -ExpandProperty OwningProcess -Unique | ForEach-Object { Stop-Process -Id $_ -Force }
Get-Process TorrServer-windows-amd64 | Stop-Process -Force
Start-Sleep -Milliseconds 600
Remove-Item (Join-Path ([Environment]::GetFolderPath('Desktop')) 'VidaaTorrServ.lnk') -Force
Remove-Item (Join-Path $env:APPDATA 'Microsoft\Windows\Start Menu\Programs\VidaaTorrServ.lnk') -Force
Remove-Item (Join-Path $env:APPDATA 'Microsoft\Windows\Start Menu\Programs\Startup\VIDAA DV Server.lnk') -Force
Remove-Item 'HKCU:\Software\Microsoft\Windows\CurrentVersion\Uninstall\VidaaTorrServ' -Recurse -Force
Start-Process cmd.exe -ArgumentList "/c timeout /t 1 /nobreak >nul & rmdir /s /q `"$InstallDir`"" -WindowStyle Hidden
'@ | Set-Content $uninstallScript -Encoding ASCII

$regKey = 'HKCU:\Software\Microsoft\Windows\CurrentVersion\Uninstall\VidaaTorrServ'
New-Item -Path $regKey -Force | Out-Null
Set-ItemProperty -Path $regKey -Name 'DisplayName' -Value 'VidaaTorrServ'
Set-ItemProperty -Path $regKey -Name 'DisplayVersion' -Value '1.6.0'
Set-ItemProperty -Path $regKey -Name 'Publisher' -Value 'VidaaTorrServ'
Set-ItemProperty -Path $regKey -Name 'DisplayIcon' -Value "$InstallDir\logo.ico"
Set-ItemProperty -Path $regKey -Name 'InstallLocation' -Value $InstallDir
Set-ItemProperty -Path $regKey -Name 'UninstallString' -Value "powershell.exe -NoProfile -ExecutionPolicy Bypass -WindowStyle Hidden -File `"$uninstallScript`""
Set-ItemProperty -Path $regKey -Name 'NoModify' -Value 1 -Type DWord
Set-ItemProperty -Path $regKey -Name 'NoRepair' -Value 1 -Type DWord

# 7. Optional firewall rule (if elevated)
$isAdmin = ([Security.Principal.WindowsPrincipal][Security.Principal.WindowsIdentity]::GetCurrent()).IsInRole([Security.Principal.WindowsBuiltInRole]::Administrator)
if ($isAdmin) {
    netsh advfirewall firewall add rule name="VIDAA DV Server" dir=in action=allow protocol=TCP localport=8090,8091 | Out-Null
    Write-Host "Firewall ports 8090, 8091 opened" -ForegroundColor Green
}

Write-Host "`nDone! Support / Поддержать: https://pay.cloudtips.ru/p/3871681d" -ForegroundColor Yellow
if (-not $NoLaunch) {
    Start-Process wscript.exe -ArgumentList "`"$vbsGui`""
}
