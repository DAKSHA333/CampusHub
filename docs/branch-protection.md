# Branch Protection Guidance

CampusHub should protect `main` before Release 1.5 changes are merged by multiple contributors or used for staging deployments.

Recommended GitHub branch protection settings for `main`:

- Require pull requests before merging.
- Require at least one approving review.
- Dismiss stale approvals when new commits are pushed.
- Require status checks to pass before merging.
- Require the CI workflow jobs:
  - `Backend tests and package`
  - `Frontend lint, test, and build`
  - `Backend V1 smoke suite`
  - `CodeQL`
  - `Security Scan`
- Require branches to be up to date before merging when team workflow allows it.
- Restrict force pushes.
- Restrict branch deletion.
- Require conversation resolution before merging.

For a solo checkpoint commit directly to `main`, run the complete local verification suite first and push only reviewed source, tests, docs, configuration examples, CI files, deployment files, and lockfiles.

Do not require deployment checks on `main` yet. CampusHub V1 source checkpoints and staging deployment are intentionally separate steps.
