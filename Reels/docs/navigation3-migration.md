# Navigation 3 Migration

Reels uses Navigation 3 **1.1.4**, strictly pinned to retain Android API 23 support.
Navigation Compose 2 and its string-route helpers have been removed.

## Ownership

- `ReelsDestination` defines serializable, typed destinations and arguments.
- `ReelsNavEntry` gives each visit an independent identity. Reopening the same
  movie deeper in a stack does not share its ViewModels with an earlier visit.
- `ReelsNavigationState` owns a saved stack for each bottom tab. Saveable-state
  and ViewModel decorators remain attached to inactive stacks.
- Back pops the current stack, then returns to the Home stack at a tab root.
  At the Home root, the Activity handles exit.
- Argument-dependent ViewModels use Hilt assisted factories. Their arguments
  come from restored navigation keys rather than implicit string route arguments.
- Existing movie and Plans URIs remain unchanged. Repeated Plans links replace
  the current Plans entry so the requested tab wins without duplicate screens.
- Activity recreation restores unconsumed requests only; a consumed intent URI
  is not replayed over the restored navigation state.

## Verification

Passed locally:

- Stage Debug build and lint.
- Production Release build, R8/resource shrinking, and lint.
- Compilation of existing Stage Debug instrumentation sources.
- A minified Stage Release smoke build, using temporary local debug signing.
- Resolved Navigation 3 runtime/UI artifacts are all 1.1.4.
- Navigation Compose 2 is absent from the Stage Debug runtime graph.
- Both Stage Debug and Production Release APKs declare minimum SDK 23.

Verified in the existing Android 16 emulator:

- Search results -> movie -> full cast -> person -> filmography -> same movie,
  followed by Back through the complete chain.
- Search query and scroll position retained while switching tabs.
- Home category navigation, Library, Settings, and a Back gesture.
- Movie deep links and both canonical Plans tab links.
- Repeated Plans links select the requested tab; Back does not reveal duplicate
  Plans entries.
- Movie Night form opens and Back dismisses the sheet without leaving Details.
  No plans were saved or removed.
- Minified-build process death restores a movie reached through Search, including
  its arguments, independently of the original launch URI.
- After returning Home from a movie deep link, process death restores Home rather
  than replaying the consumed link.

Additional verification on develop:

- Hosted Android CI passed for migration commit `adf5347`:
  https://github.com/NorbertoTaveras/reels-android/actions/runs/51005808861
- API 23 ARM64 emulator: app launch, Search results, movie arguments, category
  navigation, Back, and the Movie Nights Plans link passed using built-in UI
  automation. The CLI's layout instrumentation server does not support this
  device, so verification used the platform XML hierarchy instead.
- Android 16: portrait/landscape rotation retained Movie Details; the original
  rotation settings were restored.
- Android 16: a cancelled Back touch sequence retained Details, a completed
  gesture returned Home, and Back at Home exited to the launcher.
- Real TMDB browser authorization returned to Reels Stage, but exposed stale
  callback state captured by Navigation 3's cached entry content. The host now
  uses observable updated callback state. After installation, redelivery of the
  already-approved callback completed the connection without Finish Connection.
  The connected card's Sign out action was verified without recording account
  details.
- Fresh browser round trip after the fix: signed out of Stage, started a new
  request, and the user authorized in Chrome. The browser returned to Stage's
  Settings screen and the connected account card showed Sign out, with neither
  Approval pending nor Finish Connection present. No callback replay or manual
  Finish Connection action was used for this fresh verification.
- API 23 Stage: created one disposable Movie Night for The Batman and added both
  widget providers through the launcher's widget picker. Actual taps on the
  Next Movie Night header opened Plans -> Movie Nights, its movie artwork opened
  The Batman's details, and the Upcoming Releases header opened Plans -> Releases.
- API 23 Stage: the scheduled Movie Night generated a real countdown notification.
  Tapping its body opened Plans -> Movie Nights with the correct plan, both while
  Stage was running and after stopping its background process. No synthetic VIEW
  intent or manually sent alarm broadcast was substituted for these taps.
- API 23 Stage: rotation retained an open Movie Night form and its movie identity;
  Back dismissed the form to the same movie. Automatic rotation and the original
  unset user-rotation preference were restored afterward.
- API 23 Stage: the selected Settings tab restored after background process death.
- API 23 cleanup: cancelled and dismissed the disposable plan, verified the empty
  Movie Nights state and absence of an active Stage notification, and removed only the
  two QA widgets. Original widget bindings 2, 4, and 5 remained; temporary bindings
  6 and 7 were gone. No Start action was selected.

### Android 16 Promoted Live Updates

Verified with the Stage Debug APK on the Pixel 10 Pro XL Android 16 emulator:

- Scheduled one disposable Movie Night for The Batman, inside the countdown
  window, with reminders Off. The real countdown alarm delivered through the
  existing inexact fallback; precise-alarm access was not changed.
- The system notification record showed `PROMOTED_ONGOING`,
  `android.app.Notification$ProgressStyle`, and
  `android.requestPromotedOngoing=true`. A countdown chip appeared in the status
  bar. This verifies actual system promotion, not only a promotion request.
- Tapping the promoted countdown card in the notification shade opened
  Plans -> Movie Nights with the correct plan.
- The notification's Start now action began runtime progress. The runtime and
  paused notifications also retained `PROMOTED_ONGOING`.
- The status-bar chip expanded the runtime notification. Tapping that expanded
  card opened the active Movie Night. The runtime and paused notification-shade
  cards also opened the correct Plans tab and state.
- Repeated the chip -> expanded card -> Plans flow after simulating OS process
  death with a Stage-only process kill. Confirmed the old process was absent,
  the promoted notification survived, and a new Stage process opened the active
  plan. No manually sent VIEW intent substituted for these verification taps.
- Actual notification Pause and Resume actions updated the persisted journey.
  After repeated notification taps, one Back returned Home without exposing
  duplicate Plans entries.
- Cleanup used End night and Dismiss on this disposable plan. Both Plans tabs
  were empty as before; no active Stage notification or pending plan alarm
  remained. No Finish movie action or TMDB account mutation was performed.
- Restored `POST_NOTIFICATIONS` to denied, with its original permission flags
  and ignored app-op. Promoted-notification access remained at its original
  default and the app's Live Updates preference stayed enabled. The connected
  TMDB card still showed Sign out, without pending authorization.

The regular Reels installation and saved plans were not changed. The normal Stage
Debug APK was restored after the minified smoke check. No automated test suite
was added.

### Release Reminders, Keyguard, And Minified Build

Verified on develop revision `ce3f597`:

- Built and linted Stage Release with R8 and resource shrinking enabled. A
  temporary init script supplied local debug signing so installation could retain
  Stage's existing data. The installed APK's package flags were non-debuggable;
  no production signing configuration was changed.
- Created one disposable tracked release for The Batman: Part II through Movie
  Details. Set a custom reminder for December 22, 2026 at 2:35 PM and confirmed
  its real exact-alarm registration. The alarm delivered a standard release
  notification through the normal receiver, without an injected broadcast.
- The emulator originally had keyguard disabled. Temporarily enabled swipe-only
  keyguard, without setting a PIN. With Android reporting `showing=true`, the
  real release-notification tap dismissed keyguard and opened The Batman: Part
  II's Movie Details, not Plans or another movie.
- Created one disposable Movie Night for the same movie with a manually entered
  120-minute runtime, a 3:00 PM start, and reminders Off. The minified build posted
  a countdown with `PROMOTED_ONGOING` set by Android.
- System UI stopped redrawing during subsequent temporary-keyguard interaction.
  Restored the original disabled-keyguard setting and recovered the same emulator
  with a no-wipe reboot. No app code was changed for this emulator issue.
- After that real reboot, the minified build restored its promoted countdown.
  Tapping the actual notification opened Plans -> Movie Nights with the correct
  movie and runtime. The notification's Start now action began runtime progress.
- The active notification retained `PROMOTED_ONGOING`. Both its notification-shade
  card and status-chip -> expanded-card tap opened the active Movie Night.
  One Back after repeated taps returned Home without duplicate Plans entries.
- Used End night and Dismiss for the QA Movie Night and Stop tracking for the QA
  release. Verified both empty Plans tabs and no active Stage notifications or
  pending plan alarms.
- Restored Stage Debug, denied notification permission with the original flags,
  ignored notification app-op, default package/UID exact-alarm modes, and disabled
  keyguard. Settings again showed notifications and precise reminders Not allowed.
  TMDB remained connected. The regular Reels installation was not changed.

### Current CI

Manually dispatched Android CI on develop as the repository owner. Run
[51149068843](https://github.com/NorbertoTaveras/reels-android/actions/runs/51149068843)
passed on `ce3f5977a36022446186de9cb35e4cfd950347f0`, including the TMDB callback
fix, Stage Debug and Production Release build/lint, workflow lint, and wrapper
validation. Subsequent changes in this verification session are documentation only.

## Limits

- API 23 navigation has runtime smoke coverage, not a full device certification.
  The QA emulator showed incomplete hero artwork/rendering; this needs separate
  investigation and has not been attributed to Navigation 3.
- Fresh end-to-end TMDB browser return and automatic connection completion passed.
  The Current CI run above covers the callback fix as well as the migration.
- Actual widget taps are covered on API 23 Stage Debug; promoted countdown,
  runtime, and paused notification taps are covered on Android 16 Stage Debug.
  Android 16 Stage Release adds actual promoted countdown/runtime/chip taps and a
  real release-reminder tap from swipe-only keyguard. PIN/password unlock and
  other manufacturers' Live Update surfaces are not covered. A promoted card was
  not visible on this emulator's lock screen; its tap coverage used unlocked
  system surfaces, not keyguard.
- Saving a navigation stack does not automatically persist arbitrary ViewModel
  state. Search retains its in-memory query across tab switches, but its existing
  query reset after process death is outside this navigation migration.
- The separately observed negative countdown was fixed after migration
  verification: countdown notifications now use the system ETA instead of a
  ticking chronometer, which could run below zero between background refreshes.
  Android 16 notification records captured across a real scheduled start showed
  `android.showChronometer=false`, Ready to start, progress clamped at 100, and
  retained `PROMOTED_ONGOING`. Runtime still requires explicit Start. Stage Debug
  and Production Release build/lint passed; the disposable plan was removed and
  notification permission and exact-alarm access were restored. No new automated
  test suite was added. The earlier hosted CI run predates this display fix.
