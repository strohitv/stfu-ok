# BUG8 The arrow key right after our F10 is flaky on Windows (owner 2027-01-02)

`MenuNamesWindowsIT.theArrowKeyRightAfterOurF10LeadsIntoTheNextNamedMenu` (test 10 of docs/test-lists/BUG3a.md) was
red in the first attempt of CI runs 52952991479 and 53287605221 and green on rerun (about 2 of 25 runs since BUG3a).
UI Automation got only F10's `'Settings...' in 'File'`, then no focus event for 2.5 s; a green run gets
`'YouTube account' in 'Channel'` a few ms after the key. Runs 52789779164 and 52871852177 were the smoke test before
BUG6, not this test.

## Findings (throw-away branch spike/BUG8-lead-in-timing, never merged)
The test logged JavaFX's side (keys at the stage and at each menu popup, popups shown and hidden, focus owners, the
lead-in) on the clock of `uia/record.ps1`, which also logged focus changes of other processes and the process of
Windows' foreground window.
- Run 53291416370: the test class alone, each time in a new JVM, 80 times: all green, with the lead-in at 150 ms and
  at 400 ms.
- Run 53292102500: all UI integration tests of the module (StageHostIT first), 80 times: all green.
- Run 53294437923: the Windows job's earlier steps, then the real desktop UI step (`mvn verify -pl
  stfu-ok-testkit,stfu-ok-adapter-ui -am`) six times per job, six jobs: the first run of the step green, every later
  one red in test 10 (30 of 30). JavaFX's side: `robot RIGHT, stage focused true`, then no key at the stage or at a
  popup at all; no other process got the focus. Tests 9, 11 and 12 green, with their robot keys arriving.
- Run 53297644008: at the start of each red test 10 Windows' foreground window belongs to `WindowsTerminal`, not to
  the test's JVM (15 of 15); in every other test it is the JVM's.
- Run 53300044438: with a retry (the window to the front, the focus requested, the key pressed again when JavaFX did
  not get it within 2 s): 36 of 36 runs of the step green; the first RIGHT was lost 30 times, the second always
  arrived.

Cause: the test's first robot key goes to the terminal that is still Windows' foreground window, while JavaFX already
counts the new test window as focused. After that first key the window comes to the front as asked, and later keys
arrive. Neither a too-short wait for UI Automation nor the app's F10 or lead-in (DEC Q262 a, Q382 b, Q383 a) is the
cause: in the same runs every key that reached JavaFX led to the expected events. Why the terminal is in front only
in some real runs is not known; a second run of the step right after the first makes it certain.

## Proposal
- P1 `MenuNamesWindowsIT.press` makes sure its key reached the test window: key filters on the test window's scene
  and on every menu popup count the pressed keys. When the robot's key has not arrived within 2 s, the test brings
  its window to the front again, requests the focus and presses the key once more, at most 3 attempts. A key that
  never arrives fails the test with "the robot's <key> never reached the test window" instead of an event list that
  looks like a fault of the app. A key that arrived is never pressed again. The app is not changed; the expectations
  of tests 9-12 stay.
- P2 the Windows job runs the desktop UI step a second time right after the first (its own step, "desktop ui
  integration tests again (the terminal in front, BUG8)"). In the spike the second run always had the terminal in
  front, so P1's case is tested in every Windows run. It costs about 1.5 minutes per Windows run. (Alternative: no
  second run; P1 is then only exercised when a real run happens to have the terminal in front.)
- P3 `uia/record.ps1` prints the process of Windows' foreground window when it starts and stops; the test prints it
  with the events (not checked), for the next diagnosis.

## Tests
1. RED (P2, CI change first): on the Windows runner the second run of the desktop UI step is red in test 10, as in
   spike run 53294437923.
2. GREEN (P1): tests 9-12 green in both runs of the step; the output of the second run shows the lost first key and
   its second attempt arriving.
3. P3: the events printed by tests 9-12 start and end with the foreground window's process (seen in the log of the
   run of test 2).
4. Reliable: the branch's CI green on every job in three runs in a row (the Windows job run again twice).

## Result of test 1 (2027-01-02)
- CI run 53317205897 (P2 as a step of its own): every job green; in the second run of the step test 10 got
  `'YouTube account' in 'Channel'`, the key arrived. The spike lost the key only from the second `mvn verify` inside
  the same step. Q407; P1 is written but not committed.
