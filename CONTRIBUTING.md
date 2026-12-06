# Contributing to CampusLib

This document describes the team's development workflow and the expectations for branches, pull requests, code review, testing, and integration.

CampusLib is a Java 17 and JavaFX desktop application using Maven, Hibernate ORM, and a local SQLite database. Check the current `pom.xml` and README for the exact release configuration.

## 1. Development principles

Contributors should:

- Keep changes focused on one feature, fix, or documentation task.
- Follow the existing project architecture and coding conventions.
- Avoid introducing dependencies or frameworks that have not been approved by the team.
- Preserve the agreed MVP scope.
- Validate input and handle errors appropriately.
- Test changes before requesting review.
- Update relevant documentation when behaviour, setup, or architecture changes.
- Communicate integration risks and incomplete work clearly.

## 2. Prerequisites

The established development environment uses:

- JDK 17.
- Apache Maven 3.9.x or newer.
- Git.
- IntelliJ IDEA Community Edition (recommended).
- Scene Builder compatible with the project's JavaFX version (for FXML editing).

Use the versions in the current `pom.xml` as the source of truth.

## 3. Get the project

Clone the repository:

```powershell
git clone https://github.com/TadiwaKamhuka/campuslib-javafx.git
cd campuslib-javafx
```

Check the installed tools:

```powershell
java -version
mvn -version
git --version
```

The project should use Java 17 for compilation and execution.

## 4. Branching workflow

The shared integration branch is `develop`. Work should be performed on a dedicated branch rather than directly on `develop` or `main`.

First update your local `develop` branch:

```powershell
git switch develop
git pull --ff-only origin develop
```

Create a branch for your task:

```powershell
git switch -c feature/short-description
```

Suggested branch naming:

- `feature/book-search`
- `feature/member-management`
- `fix/login-validation`
- `docs/update-user-guide`
- `test/loan-validation`

Use a descriptive name that identifies the purpose of the change.

If you have uncommitted changes, inspect and safely commit, stash, or otherwise preserve them before switching branches. Do not discard another contributor's work.

## 5. Making changes

Before editing:

1. Read the relevant existing classes and documentation.
2. Understand the current service/repository/controller boundaries.
3. Check whether another contributor is already working on the same area.
4. Confirm the task's acceptance criteria.

While editing:

- Keep controllers focused on UI interaction and delegation.
- Put business rules and validation in service classes.
- Keep persistence operations in repositories and the persistence layer.
- Avoid direct SQL or EntityManager management in JavaFX controllers.
- Reuse established utilities and patterns where appropriate.
- Do not commit generated build output, local database files, credentials, or personal IDE files unless explicitly required.

## 6. Build and test before opening a pull request

Run a clean compilation:

```powershell
mvn clean compile
```

This removes the previous build output and compiles the project.

Run the application when the change affects runtime behaviour:

```powershell
mvn clean javafx:run
```

Perform relevant manual checks for the feature. For example:

- Authentication changes: test valid credentials, invalid credentials, roles, and session/logout behaviour.
- Member changes: test required fields, duplicate conditions, activation/deactivation, and linked-account rules.
- Book changes: test creation, editing, search, validation, and availability.
- Loan changes: test availability, duplicate active loans, loan limits, due dates, returns, and overdue handling.
- UI changes: check navigation, layout, validation messages, and refresh behaviour.

If using a standalone verification class, confirm that it exists in the current branch and inspect what it tests before running it.

In the pull request, list the exact commands and manual checks you actually completed. Report failures honestly.

## 7. Commit conventions

Use clear commit messages that explain the change.

Examples:

```text
feat: add book category filtering
fix: reject duplicate active loans
docs: update installation instructions
test: add member validation checks
refactor: centralize repository creation
```

Keep commits focused. Avoid vague messages such as `update`, `changes`, or `final`.

Before committing, inspect the changes:

```powershell
git status
git diff
```

Stage only the files belonging to your task:

```powershell
git add path/to/file
```

Commit:

```powershell
git commit -m "docs: update contribution workflow"
```

## 8. Push and open a pull request

Push your branch:

```powershell
git push -u origin HEAD
```

On GitHub:

1. Open the CampusLib repository.
2. Create a pull request from your feature branch.
3. Set the base branch to `develop`.
4. Give the PR a clear title and description.
5. Link the related task or issue when applicable.
6. Request review from the appropriate teammate(s).

A pull-request description should include:

- Purpose: what problem or requirement is addressed?
- Changes: what files or components were changed?
- Testing: which commands and manual checks were actually run?
- Risks: are there database, migration, compatibility, or integration concerns?
- Screenshots: include them for relevant UI changes.

## 9. Pull-request review expectations

Reviewers should check:

- The change meets its stated requirements.
- The implementation follows the project architecture.
- Validation and error handling are appropriate.
- Existing functionality is not unintentionally broken.
- The project compiles and relevant checks pass.
- Database and entity changes are safe and documented.
- Documentation is updated where needed.

Review feedback should be specific, respectful, and actionable.

The author should respond to review comments, make required corrections, push follow-up commits, and request another review when appropriate.

Do not approve your own pull request. Follow the repository's current review requirements and branch-protection settings.

## 10. Merging and post-merge verification

A pull request should be merged only after:

- Required reviews have been completed.
- Requested changes have been addressed.
- Relevant build and test checks have passed.
- Outstanding risks are understood.
- The PR targets the correct integration branch.

Use the merge method permitted by the repository's current GitHub settings. Do not rewrite shared branch history.

After merging:

1. Update local `develop`.
2. Confirm the merged change is present.
3. Run relevant checks if the change affects integrated behaviour.
4. Report any regression or integration issue promptly.
5. Update the associated project task.
6. Delete the feature branch only when it is no longer needed and the team workflow permits it.

## 11. Documentation contributions

Documentation changes should be submitted through the same feature-branch and pull-request process.

Relevant documentation may include:

- `README.md`
- `docs/architecture.md`
- `docs/user-guide.md`
- `docs/loan-rules.md`
- `docs/demo-script.md`
- `docs/ui-style-guide.md`

Keep documentation consistent with the current implementation. Do not describe planned functionality as available functionality.

## 12. Security and local data

- Never commit passwords, tokens, private keys, or other credentials.
- Do not commit personal database files containing real or sensitive data.
- Use only approved sample or seed data in shared demonstrations.
- Do not store plaintext passwords.
- Report suspected security issues to the project coordinator rather than publishing sensitive details.

## 13. Questions and coordination

For questions about task scope, architecture, integration order, or review expectations, contact the project coordinator/integration lead through the team's agreed communication channel.

When a task is blocked, report:
- What you were trying to do.
- The command or action that failed.
- The complete relevant error output.
- What you have already tried.

Clear communication helps the team resolve issues without duplicating work.

---

Following this workflow helps keep the `develop` branch stable, makes contributions reviewable, and provides a traceable record of how CampusLib is built and integrated.
