# Contributing

Agreed with the workplace mentor in WA0102.01 (Teams call of 10 August 2026).

## Branching model (GitHub flow)
- main always builds and passes `mvnw verify`. Nobody commits to main directly, it is protected on GitHub.
- Every piece of work starts from an up to date main on its own short-lived branch.
- Work reaches main only through a pull request that the mentor has approved.
- The branch is deleted after the merge.

| Branch type | Pattern | Example |
|---|---|---|
| Epic (WA0103 feature work) | feature/EP-xx-short-name | feature/EP-01-transaction-processing |
| Story | feature/US-xx-short-name | feature/US-01-submit-transaction |
| Work activity setup | feature/WA01xx-short-name | feature/WA0102-environment-setup |
| Tests (WA0104) | test/WA0104-short-name | test/WA0104-unit-tests |
| Build or tooling | chore/WA01xx-short-name | chore/WA0104-test-setup |
| Bug fix | fix/BUG-xx-short-name | fix/BUG-01-velocity-race |
| Documentation only | docs/short-name | docs/setup-guide-ports |

## Commit messages
Format is `type(scope) description`, written in the imperative, at most 72 characters on the first line.
The scope is the story or work activity. Example `feat(US-06) add velocity rule check`.

| Type | Use for |
|---|---|
| feat | New behaviour for a user story |
| fix | A bug fix |
| test | Adding or changing tests only |
| refactor | Code change that keeps behaviour the same |
| docs | README, SETUP, Javadoc or comments only |
| chore | Build, dependencies, configuration, tooling |

## Pull requests
- Title in the same format as a commit message, for example `feat(US-01) submit a transaction`.
- Fill in the template, including `Closes #n` so the issue closes when the pull request merges.
- One approval from the mentor and a passing local `mvnw verify` are needed before merging.
- Merge with squash merge, so main has one commit per pull request.
- WA0103 feature work uses one pull request per epic (agreed with the mentor on 24 August 2026).
  Inside the branch there is still at least one commit per story, and the pull request lists
  `Closes #n` for every story it delivers, so each issue closes on merge.

## Issues and the project board
- One GitHub issue per user story (US-01 to US-16 are issues #1 to #16).
- Labels are epic (EP-01 to EP-04), priority (must, should), type (story, bug) and points (1, 2, 3, 5).
- From WA0104 every bug gets an issue from the Bug report template with the label bug and one severity label
  (severity-high, severity-medium, severity-low). The bug ID BUG-xx goes in the title, the branch name
  and the commit scope. A bug fix branch has a `test(BUG-xx)` commit with a failing test first, then the
  `fix(BUG-xx)` commit. See docs/testing/test-plan.md section 5.
- The GitHub Projects board has the columns Backlog, Ready, In progress, In review and Done.
