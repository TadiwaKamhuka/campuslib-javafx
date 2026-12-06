# CampusLib Integration and Quality Assurance Record

**Project:** CampusLib – JavaFX Library Management System
**Repository:** https://github.com/TadiwaKamhuka/campuslib-javafx
**Primary integration branch:** `develop`
**Prepared by:** Tadiwa Kamhuka – Project Coordinator & Integration Lead
**Document status:** Project integration record; historical entries must be cross-checked against GitHub before final submission.

---

## 1. Purpose

This document records the integration and quality-assurance process used to bring independently developed CampusLib features together into the shared application.

It describes the integration responsibilities, pull-request workflow, review criteria, verification approach, and evidence that should be retained for project assessment.

This document is not a claim that one person authored all integrated code. Feature authorship, code review, testing, approval, and merging are distinct contributions and should be credited separately.

## 2. Integration responsibilities

The Project Coordinator & Integration Lead helps maintain a coherent, buildable application by:

- Coordinating the order in which feature branches are integrated.
- Checking proposed changes against the agreed MVP scope and technical standards.
- Reviewing pull requests for architectural consistency, correctness, and integration risks.
- Identifying defects, missing validation, and incompatible assumptions.
- Communicating required corrections to the relevant developer.
- Running or coordinating compilation and relevant verification checks.
- Checking that merged functionality works with the existing application.
- Maintaining awareness of branch state, outstanding reviews, and integration blockers.
- Coordinating project documentation and reporting.

A review or test should only be claimed when supported by a GitHub review, comment, commit, test output, or other retained project evidence.

## 3. Repository and technical baseline

The current repository is:

https://github.com/TadiwaKamhuka/campuslib-javafx

The current `develop` branch README and `pom.xml` should be treated as the source of truth for release-specific details.

The inspected Maven configuration specifies:

- Java source and target: 17.
- JavaFX: 21.0.2.
- Hibernate ORM and community dialects: 6.6.15.Final.
- SQLite JDBC: 3.49.1.0.
- jBCrypt: 0.4.
- JavaFX Maven Plugin: 0.0.8.
- Application entry point: `com.team.campuslib.App`.

The application uses a local SQLite database. The standard launch command documented by the project is:

```powershell
mvn clean javafx:run
```

Do not assume that a historical verification result proves the current `develop` branch passes. Run the checks against the branch or commit being assessed and record the commit hash.

## 4. Integration workflow

The team's established feature-branch and pull-request workflow is:

1. Start from an up-to-date `develop` branch.
2. Create a dedicated branch for one feature, fix, or documentation task.
3. Implement the change without committing unrelated work.
4. Compile and run relevant checks locally.
5. Push the branch to GitHub.
6. Open a pull request targeting `develop`.
7. Explain the purpose, scope, implementation, and testing in the pull-request description.
8. Request review from another team member.
9. Address review comments and push corrective commits.
10. Confirm the pull request is approved and required checks are satisfied.
11. Merge using the repository's configured GitHub merge process.
12. Update the related task and verify the resulting `develop` branch.

The repository's actual branch-protection and approval settings should be checked in GitHub before documenting them as enforced settings. Team conventions and GitHub-enforced rules are not necessarily the same thing.

## 5. Pull-request review checklist

### Scope and requirements

- Does the change address the stated issue or task?
- Does it remain within the agreed MVP scope?
- Are unrelated changes avoided?
- Are acceptance criteria clear and testable?

### Architecture

- Do JavaFX controllers delegate business operations to services?
- Is persistence access kept in the repository/persistence layer?
- Are business rules implemented in the appropriate service classes?
- Are existing shared patterns and conventions respected?
- Does the change avoid introducing unapproved frameworks or dependencies?

### Data and validation

- Are required fields validated?
- Are invalid, missing, duplicate, or inactive records handled correctly?
- Are database operations and transactions handled safely?
- Are entity relationships and loan/member/book rules preserved?
- Are error messages understandable and appropriate?

### Integration and regression risk

- Does the project compile?
- Does the feature work with the current application flow?
- Could the change break authentication, navigation, persistence, or another module?
- Are existing verification checks still relevant and passing?
- Are database changes compatible with existing local data, or are migration steps required?

### Documentation

- Are user-facing changes reflected in the user guide?
- Are architecture or database changes documented?
- Are setup instructions still correct?
- Are screenshots or demo instructions affected?

## 6. Verification approach

Verification should be appropriate to the change. Record the exact command, result, branch, and commit hash.

Common project checks include:

```powershell
mvn clean compile
```

Compiles the project from a clean build directory.

```powershell
mvn clean javafx:run
```

Builds and launches the JavaFX application.

The repository has also used standalone verification classes, including:

- `PersistenceSmokeTest`
- `LoanChecks`
- `ServiceChecks`
- `ExtraChecks`
- `Pr15AuthChecks`

These are standalone verification programs, not evidence of a comprehensive JUnit test suite. Before running one, confirm that the class still exists in the current branch and inspect its current purpose. Use the exact class name and command supported by the current project.

Manual verification may include:

- Application startup and login.
- Role-appropriate navigation and access.
- Book creation, editing, searching, and availability.
- Member creation, editing, activation/deactivation, and registration approval.
- Student sign-up and member association.
- Borrowing and returning books.
- Loan limits, due dates, overdue handling, and duplicate-loan prevention.
- Dashboard refresh after data changes.
- Persistence after restarting the application.

Do not mark a check as passed unless it was actually performed and its result was observed.

## 7. Recorded verification work

The following items are based on the project's earlier integration/review work and should be cross-checked against the corresponding GitHub pull requests and retained terminal output before formal assessment.

### PR #15 – Authentication and student/member validation

During the review and correction cycle for PR #15, the integration review focused on the relationship between student accounts and library members.

Recorded checks included:

- Creation of an active member.
- Registration using a valid member ID.
- Rejection when a member was already linked to an account.
- Rejection of a null member ID.
- Maven compilation.
- Manual use of the registration interface after the correction.

The recorded standalone `Pr15AuthChecks` run reported passing results for the active-member creation, valid registration, already-linked member rejection, and null member ID rejection checks. A later manual test reported that registration and the surrounding application flow behaved as expected.

Evidence to attach:
- PR #15 URL and review conversation.
- Corrective PR or follow-up PR URL, if separate.
- Commit hash tested.
- Relevant terminal output or test notes.
- Final review/merge record.

### Earlier integration and verification cycles

Previous project work also included reviews and checks relating to:

- Maven project setup and JavaFX application startup.
- Hibernate/SQLite persistence.
- Book and member service validation.
- Loan-related checks.
- Dashboard and observer refresh behaviour.
- Documentation updates.

For each item, add the exact PR URL, review author, merge actor, tested commit hash, command, and result after checking GitHub. Do not infer that the integration lead personally merged a PR simply because they reviewed or tested it.

### 8. Historical Pull Request Evidence (Representative Sample)

The following records provide a representative sample of completed pull
requests. They demonstrate contributor participation, review activity,
approval, and merge responsibility.

This is a five-PR sample rather than a complete record of all project
pull requests. The metadata was retrieved from GitHub using the
authenticated GitHub CLI on 7 December 2026.

| PR | Contribution | Author | Reviewer / Review Outcome | Merged By | Merge Date |
|---|---|---|---|---|---|
| [#10](https://github.com/TadiwaKamhuka/campuslib-javafx/pull/10) | Member, Loan, Auth, Session, Observer, Dashboard, seed data, checks and contract | AliMoFatouh | TadiwaKamhuka — Approved | TadiwaKamhuka | 24 Nov 2026 |
| [#13](https://github.com/TadiwaKamhuka/campuslib-javafx/pull/13) | Books catalogue preview, search and role-based actions | theNetworkHashira | TadiwaKamhuka — Approved | TadiwaKamhuka | 30 Nov 2026 |
| [#14](https://github.com/TadiwaKamhuka/campuslib-javafx/pull/14) | Books service integration and admin management | theNetworkHashira | TadiwaKamhuka — Approved (after a dismissed review) | TadiwaKamhuka | 30 Nov 2026 |
| [#15](https://github.com/TadiwaKamhuka/campuslib-javafx/pull/15) | Student authentication and member validation fix | lis05h | TadiwaKamhuka — Approved | TadiwaKamhuka | 2 Dec 2026 |
| [#16](https://github.com/TadiwaKamhuka/campuslib-javafx/pull/16) | Frontend/backend integration | AliMoFatouh | TadiwaKamhuka — Approved (after dismissed reviews) | TadiwaKamhuka | 2 Dec 2026 |

**Evidence interpretation:**

- Author identifies the contributor who opened the pull request.
- Reviewer identifies the account that submitted the recorded approval.
- Merged By identifies the account that completed the merge.
- Dismissed reviews are not counted as final approvals where a later
  approval is recorded.
- Merge dates are based on GitHub's recorded merge timestamps (UTC).
- This metadata table does not independently establish which automated
  or manual tests passed. Testing evidence should be recorded separately
  using actual build output, check results, and manual verification notes.

## 9. Evidence retention recommendations

For each substantial review or integration, retain:

1. Pull-request URL and title.
2. Review comments and review state.
3. Merge actor and merge commit or squash commit, as shown by GitHub.
4. Commit hash used for testing.
5. Commands executed.
6. Relevant successful output or failure details.
7. Defects identified and the corrective change that resolved them.
8. Any remaining limitations or follow-up tasks.

Prefer links to original GitHub records over screenshots alone. Screenshots can supplement, but should not replace, the underlying records.

## 10. Known limitations and accuracy requirements

- A low personal commit count does not, by itself, measure review or integration work.
- GitHub commit authorship, PR review activity, and merge attribution are separate records.
- A documentation commit made now demonstrates the creation of this record; it does not retroactively prove historical review or merge activity.
- Do not claim that every PR was reviewed, tested, approved, or merged by the integration lead.
- Do not describe a team convention as a GitHub-enforced branch-protection rule without checking repository settings.
- Do not claim that the full application was regression-tested unless the relevant checks were actually run.
- Historical test results should identify the commit or branch on which they were obtained.

## 11. Summary

The integration and QA role contributes to the reliability of CampusLib by coordinating feature integration, reviewing changes against shared standards, identifying defects, arranging corrective work, and verifying the combined application.

The strongest evidence of this work is the combination of:
- GitHub pull-request reviews and comments.
- GitHub merge records.
- Commit and branch history.
- Recorded test commands and outputs.
- Corrective follow-up changes.
- This integration and QA record.

This document should be updated as the final release is prepared and should link to verifiable repository evidence wherever possible.
