# Submit-WM04DefectFix.ps1   (WM04 WA0103.04, MANDLA_JIANE)
# Commits the DEF-01 fix on a fix branch and opens the pull request. Run from the repository root.
#   .\scripts\wm04\Submit-WM04DefectFix.ps1 -Issue <DEF-01 issue number>
param([Parameter(Mandatory = $true)][int]$Issue)
$ErrorActionPreference = 'Stop'
git switch -c fix/DEF-01-nosniff-header
git add src/main/java/za/co/mindworx/wm03/web/SecurityHeadersFilter.java `
        src/test/java/za/co/mindworx/wm03/web/TransactionControllerTest.java `
        "bruno/wm03-transaction-service/WM04/08 RET Retest DEF-01" `
        docs/testing/wm04/defects scripts/wm04
git commit -m "fix(DEF-01) add X-Content-Type-Options nosniff to every response" -m "Refs #$Issue. The issue is closed after retest, not by the merge."
git push -u origin fix/DEF-01-nosniff-header
$body = (Get-Content docs/testing/wm04/defects/fix-DEF-01-pull-request-body.md -Raw) -replace '#ISSUE', "#$Issue"
$tmp = New-TemporaryFile
Set-Content -Path $tmp -Value $body -Encoding utf8
gh pr create --base main --title "fix(DEF-01) X-Content-Type-Options nosniff on every response" --body-file $tmp
Remove-Item $tmp
gh pr view --web
