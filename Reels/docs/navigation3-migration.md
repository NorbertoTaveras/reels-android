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

The regular Reels installation and saved plans were not changed. The normal Stage
Debug APK was restored after the minified smoke check. No automated test suite
was added.

## Limits

- API 23 compatibility was checked through dependency resolution, manifest
  merging, lint and packaged APK metadata, not an API 23 runtime device.
- A real TMDB browser sign-in round trip was not performed. Callback routing and
  pending-request restoration remain wired through the existing Settings flow.
- Widget/notification URIs were exercised with Android VIEW intents, not by
  creating new widgets or notifications.
- Saving a navigation stack does not automatically persist arbitrary ViewModel
  state. Search retains its in-memory query across tab switches, but its existing
  query reset after process death is outside this navigation migration.
