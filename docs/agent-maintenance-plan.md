# KuroToon: ongoing reliability, quality and UX work

This is a standing engineering brief for the coding agent. Work iteratively: inspect, prioritize, implement, test, review, document, commit, and repeat. Do not treat this as a mandate for risky rewrites or endless feature churn. Every change must solve a real problem and preserve working behaviour.

## Immediate incident: Android Compose duplicate-key crash

**Evidence:** user-supplied Android crash log from KuroToon 0.24.0 on Android 11 / Infinix X689B, captured 2026-12-21.

Fatal exception:
```
java.lang.IllegalArgumentException:
Key "source-690123758188633713" was already used.
If you are using LazyColumn/Row please make sure you provide a unique key for each item.
```

The stack enters Compose lazy-layout measurement through Material 3 `MenuKt`, while a scroll/re-measure is in progress. The exception is thrown on the main thread and terminates the app. The same key and failure recur in the supplied log.

### Required investigation and fix

- Trace where the `source-690123758188633713` key is generated and which source/menu/list owns it. The log does **not** prove which exact screen or composable is responsible; establish that from code and reproduction rather than guessing.
- Audit the relevant `LazyColumn`, `LazyRow`, `items`, `itemsIndexed`, dropdown/menu and nested lazy content for duplicate keys, unstable positional keys, reused IDs across sections, and collisions when the same source appears in multiple UI groups.
- Ensure each item key is stable across recomposition and unique within the owning lazy layout. Prefer a stable domain identity; if one entity can appear in multiple sections, compose a deterministic key from section identity plus entity identity. Do not use random keys or indexes as a superficial workaround where items can reorder.
- Check grouping, filtering, sorting, loading placeholders, retry states, and list updates for collisions. Include duplicate-source and repeated-entry test fixtures.
- Add a regression test that would fail with duplicate keys and pass after the fix. Add a UI/instrumentation test for the affected menu/list if the project test setup supports it.
- Reproduce the original crash path on a device/emulator, scroll the relevant menu/list, trigger recomposition and data refresh, and verify no crash. Test empty, loading, error, duplicate and large-list states.
- Verify the fix does not break source selection, extension management, navigation, or accessibility semantics.

**Do not mark this incident fixed** until the offending key-generation path is identified, the regression is covered, and the relevant flow has been exercised. Record any remaining device-only verification honestly.

## Separate incident: episode music HTTP 403

The same log records repeated `eu.kanade.tachiyomi.network.HttpException: HTTP error 403` from `kurotoon.reader.sound.EpisodeMusic$load`, through `ReleaseServiceImpl.latest` and `BedtimeKt$rememberBedtimeWarmth`.

This is separate from the fatal Compose exception and should be investigated independently:

- Trace the exact request URL, host, redirect chain, response metadata and calling code without logging cookies, tokens, personal data or signed URLs.
- Determine whether the 403 is from an upstream endpoint, an expired/invalid URL, required headers, unsupported content, rate limiting, or access policy. Do not assume which cause applies.
- Check whether the release/latest lookup is being used appropriately in the episode-music path and whether failures are being surfaced from the correct layer.
- Handle 403 as a recoverable media failure: keep the reader usable, stop/retry safely, show a clear non-blocking message where useful, and fall back to user-selected ambience or silence. Avoid repeated rapid retries.
- Respect upstream authorization and access controls. Do not attempt to bypass a site's restrictions.
- Add tests for 403, timeout, offline, malformed response, missing track, and successful playback. Document whether the source itself must change.

## Other log observations

- Android vendor property access-denied messages and the ION ioctl warning appear device/vendor-related and are not currently proven app defects. Do not spend time chasing them unless they correlate with a reproducible user-facing problem.
- The crash-log sharing attempt includes a FileProvider permission denial when another process reads the exported cache URI. Audit the crash-log share flow, URI grant flags, chooser/intent handling and provider configuration. Verify sharing to common targets on Android 11 and newer. Keep the provider non-exported; grant temporary access correctly rather than weakening provider security.

## Standing product-quality priorities

Continuously inspect the whole app and improve the following areas when evidence and impact justify the work:

1. **Reliability:** crashes, ANRs, lifecycle/recomposition bugs, coroutine cancellation, race conditions, memory leaks, corrupted state, and graceful recovery.
2. **Reader quality:** image loading and decoding, long-strip and paged reading, scroll restoration, page progress, rotation, zoom, gestures, prefetching, caching, memory pressure and low-memory devices.
3. **Sources and discovery:** source health, timeouts, retries, rate limits, extension compatibility, search correctness, duplicate merging, sorting, empty/error states and clear diagnostics.
4. **Downloads and offline:** resumable downloads, integrity checks, storage permission changes, low-space handling, background work, cancellation, retries and reliable offline playback/reading.
5. **Data safety:** backups and restores, migrations, progress/history integrity, duplicate handling, import/export validation and recovery from interrupted writes.
6. **Performance and battery:** startup time, scrolling smoothness, recomposition scope, unnecessary network/database work, image cache limits, background activity and battery/network usage. Measure before and after.
7. **UX and quality of life:** fewer steps for common tasks, sensible defaults, discoverable controls, useful search/filter/sort, undo for destructive actions, clear feedback, consistent navigation, polished loading/empty/error states and helpful settings search.
8. **Accessibility and localization:** TalkBack labels/order, touch targets, contrast, font scaling, reduced motion, keyboard/navigation support where relevant, and all user-facing strings in the localization system.
9. **Privacy and security:** least-privilege permissions, secure storage, safe WebView configuration, no secrets or private reading data in logs/analytics, safe external intents and dependency hygiene. Preserve KuroToon's privacy promises.
10. **Visual consistency:** maintain the established KuroToon design language; improve clarity and consistency without adding visual noise or gratuitous animation.

## Definition of done for every task

- Root cause or user need is clearly stated and supported by code, logs, tests or reproducible behaviour.
- Implementation is focused, maintainable and consistent with project architecture and conventions.
- Regression coverage is added or an explicit reason is recorded when automation is not feasible.
- Relevant format checks, unit tests, migration checks and build tasks pass; failures are reported, not hidden.
- The changed flow is manually checked on a phone-sized and tablet-sized layout when UI is affected.
- Accessibility, localization, privacy, offline behaviour and performance impact are considered.
- Diff is reviewed for unrelated changes, dead code, TODOs, debug logging, secrets and misleading documentation.
- Commit message describes the user-visible or engineering outcome. Do not add AI/bot attribution trailers; follow repository contribution guidance.
- Update the next-work notes with verified status, evidence, test results, unresolved risks and the next highest-impact item.

## Work cadence

After each verified task, re-scan recent changes and the remaining backlog, then select the next highest-impact item. Prefer a sequence of small, complete improvements over one enormous rewrite. Do not start several risky changes in parallel. Never push a speculative fix merely to keep the activity loop moving. If the environment cannot run Android tests or device checks, state that limitation and leave the task marked partially verified.

## Status of the 2026-12-21 incidents

- **Duplicate-key crash:** fixed in 105ae4e. Root cause: `GetEnabledSources` lists the last used source twice (a second `isUsedLast` copy for Browse's "Last used" group). Home (`KuroHomeViewModel.sourceIds`) and Tag everywhere built rows from those ids and keyed them `source-<id>`, so after opening a source from Browse, a Home whose first four sources included it had two rows with the same key. Both now use `distinctCatalogueSourceIds` (unit test `HomeSourcesTest`); Browse also drops exact duplicates by `Source.key()`. QA journey `60_home_last_used.txt` opens a source and returns to Home. The `MenuKt` frame in the trace is Compose's measure path, not the owner of the key. Device check on the reporter's phone is still pending.
- **HTTP 403:** not from episode music: `WebtoonBgm.streamUrl` never throws (it returns null and the player backs off). The `HttpException` comes from `awaitSuccess` in `ReleaseServiceImpl.latest`, the app update check, which GitHub's anonymous API rate-limits per IP (60 an hour; mobile networks share addresses). Fixed in 688f508: on 403/429 the check follows `github.com/<repo>/releases/latest` to the tag (unit test `ReleaseFromTagUrlTest`). The other frames in that log entry are coroutine stack recovery, not callers.
- **Crash-log share permission denial:** the chooser intent had no grant of its own, so the share sheet's preview read was denied. The chooser now carries the URI as clip data with `FLAG_GRANT_READ_URI_PERMISSION`; the provider stays non-exported. Compiles; sharing to common targets on a real Android 11 device is still unverified.
