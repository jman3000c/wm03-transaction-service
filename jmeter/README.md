# WM04 JMeter plans (MANDLA_JIANE)

Non-functional test plans for WM04 WE01, written in WA0102.03 and run in WA0103.02.
Start the application on wm04_test first with scripts/wm04/Start-WM04App.ps1. Open a plan in the
JMeter GUI only to look at it or change it. Load runs are always non GUI (WA0101 T-04).

| Plan | Test case | Load |
|---|---|---|
| WM04_NFR01_Baseline.jmx | TC-NFR-001 | 1 user, 50 requests |
| WM04_PERF01_Load.jmx | TC-PERF-001 | 20 users for 10 minutes |
| WM04_PERF02_Stress.jmx | TC-PERF-002 | 10 to 50 users in steps of 10 every 2 minutes |
| WM04_PERF03_Burst.jmx | TC-PERF-003 | 10 users at the same moment on account 4204100999 |

Run from this folder in PowerShell, for example

```powershell
jmeter -n -t WM04_PERF01_Load.jmx -l results\perf01.jtl -e -o results\perf01-report
```

wm04_load_accounts.csv holds the 200 load accounts 4204100001 to 4204100200 created by
src/main/resources/db/scripts/wm04/03_test_data.sql. The results folder is not committed.
