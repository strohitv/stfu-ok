# Progress
Last session: 2026-12-09, step C16 done (tag step-C16), after C15.
C16 (spec/08, DEC Q53-Q55): outbound TaskbarProgressPort (fake only) and
TaskbarProgressService (bean, subscribes to the events): batch byte
progress, states ERROR > PAUSED > INDETERMINATE > NORMAL, clearing starts
a new batch, value throttled to 250 ms with a trailing update, states and
clearing at once, a throwing adapter is logged.
Paused relies on RUN_STATE_CHANGED; the run counts as stopped until it
starts, so a routine started without run control shows "paused".
Later (adapter step): Windows/macOS java.awt.Taskbar, Linux D-Bus
(dbus-java, DEC Q13), no-op in headless modes, adapter contract tests and
the manual verification checklist in the README.
Next by plan order: see docs/PLAN.md.
Last run: mvn clean verify green: 439 unit tests (420 testkit, 19 app), 14 ITs.
