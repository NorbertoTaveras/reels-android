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
- Cleanup: cancelled and dismissed the disposable plan, verified the empty Movie
  Nights state and absence of an active Stage notification, and removed only the
  two QA widgets. Original widget bindings 2, 4, and 5 remained; temporary bindings
  6 and 7 were gone. No Start action was selected.

The regular Reels installation and saved plans were not changed. The normal Stage
Debug APK was restored after the minified smoke check. No automated test suite
was added.

## Limits

- API 23 navigation has runtime smoke coverage, not a full device certification.
  The QA emulator showed incomplete hero artwork/rendering; this needs separate
  investigation and has not been attributed to Navigation 3.
- Fresh end-to-end TMDB browser return and automatic connection completion passed.
  Both builds and lint passed locally for the callback fix; the hosted CI result
  above covers the original migration commit only.
- Actual widget and countdown-notification tap coverage above is on API 23 Stage
  Debug. Android 16 promoted Live Update surfaces and release-reminder notifications
  were not generated during this navigation verification; their URI destinations
  have separate VIEW-intent coverage, not equivalent surface-level coverage.
- Saving a navigation stack does not automatically persist arbitrary ViewModel
  state. Search retains its in-memory query across tab switches, but its existing
  query reset after process death is outside this navigation migration.
