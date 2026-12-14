# =====================================================================
# Start-WM04App.ps1   (WM04 WA0102.03, MANDLA_JIANE)
# Starts the system under test against the WM04 test database wm04_test (WA0101 C-02, C-13).
# Run from the repository folder in PowerShell. DB_PASSWORD must already be set for wm03_app.
# =====================================================================
if (-not $env:DB_PASSWORD) { Write-Host 'Set DB_PASSWORD for wm03_app first' -ForegroundColor Red; exit 1 }
$env:DB_URL = 'jdbc:postgresql://localhost:5434/wm04_test'
$env:SPRING_PROFILES_ACTIVE = 'local'
New-Item -ItemType Directory -Force -Path logs | Out-Null
$env:LOGGING_FILE_NAME = "logs\wm04-run-$(Get-Date -Format 'yyyy-MM-dd').log"
Write-Host "Database $env:DB_URL" -ForegroundColor Cyan
Write-Host "Run log  $env:LOGGING_FILE_NAME" -ForegroundColor Cyan
git log -1 --format='Build under test %h %s'
.\mvnw.cmd spring-boot:run
