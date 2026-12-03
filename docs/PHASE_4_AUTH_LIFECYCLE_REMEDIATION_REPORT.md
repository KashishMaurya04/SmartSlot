# Phase 4 — Authentication, Login UI and Lifecycle Remediation Report

**Date:** 2026-12-02  
**HEAD:** `61bfb76` (Phase 4 still uncommitted)

## 1. Login messages — causes

| Message | Branch |
|---|---|
| `Invalid username or password.` | `AuthenticationService` credential/role/status failure (`AuthenticationException` with generic text). Operator evidence at 14:24:03 is consistent with wrong password or non-matching credentials — **not** proven as DB outage. |
| `Unable to sign in. Check configuration and try again.` | Non-`AuthenticationException` / non-`ConfigurationException` path in the login SwingWorker **or** unexpected runtime wrapped by `AuthenticationService` as infrastructure failure. Strong residual candidate before this fix: **shell open threw after a successful authenticate**, and the old controller treated that as a generic login failure (and previously called `onSuccess` before `openShell`). |

DB was Connected in the screenshot, so a pure connectivity outage is unlikely for the second message unless a later JDBC call failed.

## 2. Authentication diagnostics

- `AuthenticationService` logs sanitized `JdbcFailureDiagnostics` for persistence/unexpected failures (category, exception class, SQLState, vendor code; never passwords/hashes).
- Unexpected runtime failures map to `GENERIC_INFRASTRUCTURE_FAILURE`.
- Controller unwraps nested `ExecutionException`, logs unexpected failures, and separates shell-open errors from credential failures.
- Login no longer reports shell construction failures as a silent post-success error on a disposing frame: shell is built **before** disposing the login window.

## 3. Error clipping root cause

`LoginFrame` forced `formCard` preferred size to **380×280** with `GridBagConstraints.fill=NONE`, so taller content (welcome + FormFields + button + message) was clipped.  
`FormField` also used `GridLayout(2,1)` giving the unused inline error row equal height to the input, wasting vertical space.

## 4. Login layout corrections

- Removed fixed form card height; reserved a dedicated multi-line message area (min ~48px).
- FormField natural heights; login fields skip unused inline error rows.
- Matched username/password preferred heights; password Show/Hide margin alignment.
- Reduced brand stack whitespace; centered constrained-width form retained; navy/blue styling preserved.

## 5–7. Lingering threads and shutdown

**Analysis:** `main` returns after `invokeLater`; EDT + SwingWorker pool threads are non-daemon. Maven `exec:java` waits on them. `mysql-cj-abandoned-connection-cleanup` is Connector/J infrastructure (no app pool). Phase 4 login creates many module `SwingWorker`s — they lingered after window close when exit was abrupt.

**Corrections:**
- `UiWorkers` tracks/cancels app-owned workers.
- `AsyncUi` and controller auth/dashboard/status workers register with `UiWorkers`.
- `ApplicationLifecycle` idempotent shutdown: stop accepting → cancel workers → clear session → dispose windows → `System.exit` (desktop exit after cleanup, not a timeout hack).
- Login/shell window close uses controlled shutdown; logout uses `prepareForRelogin` (cancel workers, clear session, accept new work) without shutting down the JVM.

## 8. Files

`AuthenticationService`, `DesktopApplicationController`, `LoginFrame`, `FormField`, `PasswordFieldPanel`, `MainShellFrame`, `AsyncUi`, `UiWorkers` (new), `ApplicationLifecycle` (new), `SmartSlotApplication`, tests, README/docs.

## 9–10. Tests / offline

Offline `mvn clean verify` results recorded in the session after this change. Added: login failure classification, UiWorkers, ApplicationLifecycle prepare-for-relogin.

## 11. Live IT

CRED_ABSENT or operator re-run required in agent shell.

## 12. Baseline

688 / users=1 unchanged by design.

## 13. Launch command

```powershell
mvn -q exec:java
```

Close via the application window (login X or shell Exit) so lifecycle shutdown runs.

## 14. Manual checks

- Wrong password → Invalid username or password (fully visible).
- Correct admin password → shell opens; no spurious infrastructure message.
- Longer error text wraps without clipping at 1366×768.
- Logout → login again works.
- Window close terminates without relying on Maven timeout alone.

## 15. Acceptance

Conditional on operator manual login + exit verification. Do not start Phase 5 until accepted. No commit in this pass.
