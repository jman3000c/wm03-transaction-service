<#
.SYNOPSIS
    WM03 WA0102.03 build evidence (MANDLA_JIANE).

.DESCRIPTION
    Runs the Maven Wrapper dependency tree and the full verify build, and saves the console output
    under scripts\output with the evidence file names. Needs DB_PASSWORD set, because
    EnvironmentSmokeTest connects to wm03_txn.

.EXAMPLE
    powershell -ExecutionPolicy Bypass -File .\scripts\capture-build-evidence.ps1
#>
$root = Split-Path $PSScriptRoot -Parent
$out  = Join-Path $PSScriptRoot "output"
New-Item -ItemType Directory -Force -Path $out | Out-Null
$mvnw = Join-Path $root "mvnw.cmd"
if (-not (Test-Path $mvnw)) { Write-Error "mvnw.cmd not found. Run SETUP.md step 7 first."; exit 1 }
if (-not $env:DB_PASSWORD)  { Write-Warning "DB_PASSWORD is not set, EnvironmentSmokeTest will fail. See SETUP.md step 6." }

Push-Location $root
try {
    $tree = Join-Path $out "MANDLA_JIANE_SE_WE01_WA0102.03_Maven_Dependency_Tree.txt"
    & $mvnw -q dependency:tree "-DoutputFile=$tree"
    Write-Host "Dependency tree saved to $tree"

    $verify = Join-Path $out "MANDLA_JIANE_SE_WE01_WA0102.03_Maven_Verify_Output.txt"
    # cmd /c merges stderr into stdout, so Windows PowerShell does not show Mockito warnings as red NativeCommandError text
    cmd /c "`"$mvnw`" verify 2>&1" | Tee-Object -FilePath $verify
    Write-Host "Build output saved to $verify"

    $report = Join-Path $root "target\surefire-reports\TEST-za.co.mindworx.wm03.EnvironmentSmokeTest.xml"
    if (Test-Path $report) {
        Copy-Item $report (Join-Path $out "MANDLA_JIANE_SE_WE01_WA0102.03_Surefire_EnvironmentSmokeTest.xml") -Force
        Write-Host "Surefire report copied"
    }
} finally {
    Pop-Location
}
