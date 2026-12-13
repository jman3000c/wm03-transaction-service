<#
.SYNOPSIS
    WM03 WA0102.02 environment check (MANDLA_JIANE).

.DESCRIPTION
    Prints the versions of every tool on the approved WM03 tool list and checks that PostgreSQL 16
    answers on port 5434. Writes the same text to a file that goes into the Evidence folder.
    It never prints the database password, only whether DB_PASSWORD is set.

.EXAMPLE
    powershell -ExecutionPolicy Bypass -File .\scripts\check-environment.ps1
#>
param(
    [string]$OutFile = (Join-Path $PSScriptRoot "output\MANDLA_JIANE_SE_WE01_WA0102.02_Environment_Check_Output.txt")
)

$lines = New-Object System.Collections.Generic.List[string]
function Add-Line([string]$text) { $lines.Add($text); Write-Host $text }

function Run-Tool([string]$title, [scriptblock]$command) {
    Add-Line ""
    Add-Line "== $title"
    try {
        $output = & $command 2>&1 | ForEach-Object { "$_" }
        if (-not $output) { $output = "(no output)" }
        $output | ForEach-Object { Add-Line "   $_" }
    } catch {
        Add-Line "   NOT FOUND - $($_.Exception.Message)"
    }
}

Add-Line "WM03 environment check - MANDLA_JIANE"
Add-Line ("Run at " + (Get-Date -Format "yyyy-MM-dd HH:mm") + " on " + $env:COMPUTERNAME)
Add-Line ("Windows " + [System.Environment]::OSVersion.VersionString)

Run-Tool "Java runtime (java -version)" { java -version }
Run-Tool "Java compiler (javac -version)" { javac -version }
Add-Line ("   JAVA_HOME = " + $env:JAVA_HOME)
Run-Tool "Maven (mvn -v)" { mvn -v }
if (Test-Path (Join-Path $PSScriptRoot "..\mvnw.cmd")) {
    Run-Tool "Maven Wrapper (mvnw.cmd -v)" { & (Join-Path $PSScriptRoot "..\mvnw.cmd") -v }
}
Run-Tool "Git (git --version)" { git --version }
Run-Tool "Git identity" { "user.name  = " + (git config --get user.name); "user.email = " + (git config --get user.email) }
Run-Tool "Git remote" { git -C (Join-Path $PSScriptRoot "..") remote -v }
Run-Tool "VS Code (code --version)" { code --version }
Run-Tool "VS Code extensions" { code --list-extensions --show-versions }

Add-Line ""
Add-Line "== Bruno"
$bruno = @("$env:LOCALAPPDATA\Programs\bruno\Bruno.exe", "$env:ProgramFiles\Bruno\Bruno.exe") | Where-Object { Test-Path $_ } | Select-Object -First 1
if ($bruno) { Add-Line ("   Bruno " + (Get-Item $bruno).VersionInfo.ProductVersion + " at " + $bruno) } else { Add-Line "   Bruno.exe not found in the default install folders" }

Add-Line ""
Add-Line "== PostgreSQL ports on localhost"
foreach ($port in 5432, 5433, 5434) {
    $open = (Test-NetConnection -ComputerName localhost -Port $port -WarningAction SilentlyContinue).TcpTestSucceeded
    $note = if ($port -eq 5434) { "PostgreSQL 16, used by WM03" } else { "other PostgreSQL version, not used by WM03" }
    Add-Line ("   port $port open = $open   ($note)")
}

Add-Line ""
Add-Line "== Application settings"
Add-Line ("   DB_PASSWORD set = " + [bool]$env:DB_PASSWORD + "   (value not shown)")
Add-Line ("   DB_URL          = " + $(if ($env:DB_URL) { $env:DB_URL } else { "(not set, default jdbc:postgresql://localhost:5434/wm03_txn)" }))

New-Item -ItemType Directory -Force -Path (Split-Path $OutFile) | Out-Null
$lines | Set-Content -Path $OutFile -Encoding UTF8
Write-Host ""
Write-Host "Saved to $OutFile"
