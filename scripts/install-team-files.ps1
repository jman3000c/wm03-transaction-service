<#
.SYNOPSIS
    Copies the shared GitHub and VS Code team files into place (MANDLA_JIANE, WM03 WA0102).

.DESCRIPTION
    The pull request template, issue templates and VS Code settings were delivered in team-files
    because the .github and .vscode folders could not be written remotely. Run this once from the
    project folder. It copies team-files\github to .github and team-files\vscode to .vscode, then
    you can delete the team-files folder before the first commit.

.EXAMPLE
    powershell -ExecutionPolicy Bypass -File .\scripts\install-team-files.ps1
#>
$root = Split-Path $PSScriptRoot -Parent
Copy-Item (Join-Path $root "team-files\github") (Join-Path $root ".github") -Recurse -Force
Copy-Item (Join-Path $root "team-files\vscode") (Join-Path $root ".vscode") -Recurse -Force
Get-ChildItem (Join-Path $root ".github"), (Join-Path $root ".vscode") -Recurse -File | ForEach-Object { Write-Host "installed $($_.FullName)" }
Write-Host "Done. Delete the team-files folder, then continue with SETUP.md."
