# stfu-ok Updater helper for Windows (DEC Q127, Q130, J6, J7).
# Waits until the app has ended, installs the per-user .msi with msiexec (which rolls back a failed install by
# itself), then starts the app again, the new or the old version. Everything goes to the log file.
param(
    [int]$AppPid,
    [string]$Installer,
    [string]$App,
    [string]$Log,
    [string]$Msiexec = "msiexec.exe"
)
New-Item -ItemType Directory -Force -Path (Split-Path -Parent $Log) | Out-Null
function Write-Log([string]$Text) {
    Add-Content -Path $Log -Value ("{0} {1}" -f (Get-Date).ToUniversalTime().ToString("yyyy-MM-ddTHH:mm:ssZ"), $Text)
}
Write-Log "updating $App from $Installer"
try { Wait-Process -Id $AppPid -ErrorAction Stop } catch { }
$process = Start-Process -FilePath $Msiexec -ArgumentList @("/i", "`"$Installer`"", "/passive", "/norestart") -Wait -PassThru
if ($process.ExitCode -eq 0 -or $process.ExitCode -eq 3010) {
    Write-Log "updated"
    Remove-Item -Force -ErrorAction SilentlyContinue $Installer
} else {
    Write-Log "install failed: msiexec ended with $($process.ExitCode); the old version stays"
}
Start-Process -FilePath $App
