# =====================================================================
# Setup-WM04GitHub.ps1   (WM04 WA0102.03, MANDLA_JIANE)
# Creates the WM04 defect labels and pushes the test design for review in one pull request
# (WA0101 C-06, C-12). Run once from the repository folder in PowerShell. Needs Git and gh logged in.
# =====================================================================
$ErrorActionPreference = 'Stop'
$repo = 'jman3000c/wm03-transaction-service'

Write-Host 'Creating labels' -ForegroundColor Cyan
gh label create wm04 --repo $repo --color 0E8A16 --description 'Found in WM04 software testing' --force
gh label create severity-high   --repo $repo --color B60205 --description 'Fraud missed, wrong data or internals leak' --force
gh label create severity-medium --repo $repo --color D93F0B --description 'Valid request refused or audit out of step' --force
gh label create severity-low    --repo $repo --color FBCA04 --description 'Wrong code for unrealistic input or wording' --force
gh label create priority-P1 --repo $repo --color 5319E7 --description 'Fix before the next test cycle' --force
gh label create priority-P2 --repo $repo --color 1D76DB --description 'Fix within the execution window' --force
gh label create priority-P3 --repo $repo --color C5DEF5 --description 'Fix if time allows' --force

Write-Host 'Pushing the test design branch' -ForegroundColor Cyan
git switch main
git pull
git switch -c test/wm04-test-design
git add bruno/wm03-transaction-service/WM04 src/main/resources/db/scripts/wm04 jmeter scripts/wm04 docs/testing/wm04 .gitignore
git commit -m 'test(WM04) test cases, Bruno WM04 folders, wm04_test data scripts and JMeter plans'
git push -u origin test/wm04-test-design
gh pr create --repo $repo --base main --head test/wm04-test-design `
  --title 'test(WM04) test cases, test data and setup' `
  --body-file docs/testing/wm04/pull-request-body.md
gh pr view --web
