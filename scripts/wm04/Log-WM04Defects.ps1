# Log-WM04Defects.ps1   (WM04 WA0103.03, MANDLA_JIANE)
# Logs the cycle 1 defects as GitHub issues with the WM04 labels. Run from the repository root.
$ErrorActionPreference = 'Stop'
gh label create bug --color d73a4a --description "Something is not working" --force
gh issue create --title "DEF-01 X-Content-Type-Options header missing on API responses" `
    --body-file docs/testing/wm04/defects/DEF-01.md `
    --label wm04 --label bug --label severity-low --label priority-P2
gh issue create --title "DEF-02 Health endpoint shows component details while the database is down" `
    --body-file docs/testing/wm04/defects/DEF-02.md `
    --label wm04 --label bug --label severity-low --label priority-P3
gh issue list --label wm04 --state all
