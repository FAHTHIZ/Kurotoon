# Changelog

All notable changes to KuroToon are documented here. Versions follow
[Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [0.24.1] - 2026-12-21

### Fixed
- The app no longer crashes on Home after you open a source from Browse ("Key source-… was already used"). The last used source is listed twice for Browse, and Home and Tag everywhere turned both copies into rows with the same key
- Checking for updates no longer fails with "HTTP error 403" on networks that share an address: when GitHub's API rate-limits the check, the app reads the latest release from the release page instead
- Sharing crash logs (or any shared file) gives the share sheet itself read access, so its preview no longer hits a FileProvider permission denial on Android 10 and newer

## [0.24.0] - 2026-12-21

### Fixed
- Browsing a source no longer shows Popular twice when the source has its own sort called Popular (or Latest)
- Search bars no longer drop letters when you type fast: a slow screen could put back the text from a keystroke earlier, so "Webtoons" came out as "Weboons"
- Home: pull to refresh keeps each row's covers until the new ones arrive, and a row whose source fails to refresh keeps what it showed instead of turning into an error
- Migration no longer waits forever on a source that stops answering while it fetches chapters or a cover, and leaving the screen stops those requests
- Library updates: a source whose site is down no longer holds up the whole update. After three of its series fail in a row (no connection, timed out, blocked or server error), the rest of that source is skipped for this run and listed as skipped in update errors. Cancelling an update no longer records the series in progress as failed
- Migration: a source that doesn't answer a search within 20 seconds counts as not having the series, so one dead site no longer stalls finding a new home for the rest
- Universal search: a source that never answers no longer keeps the search "still asking" forever. Each source gets 20 seconds once it's actually asked (waiting in line doesn't count) and then shows as timed out
- Home rows and a tag browsed on every source get the same 20-second limit, and a row you switch or refresh mid-load is no longer marked as failed
- Universal search: a failed source says what went wrong in plain words (offline, timed out, blocked, server trouble) instead of a raw error, and "1 source could not answer" reads naturally
- Series page: opening a chapter and leaving it on its first page now switches the button to Resume, matching Home
- Keiyoushi and other stores that moved to the new single-file index (index.pb) work again: old index.min.json links, tachiyomi:// links and backups fall back to the new index, and a store you already added keeps listing its extensions and moves to the new address on the next refresh
- Store links copied as github.com/…/raw/… resolve to the file itself; the add dialog's hint mentions index.pb
- Home: the Up next card no longer squeezes its Resume button out of sight when the series has a long title; the card grows to fit and long titles stop at two lines
- Counts read naturally: "1 chapter across 1 series", "1 chapter in the queue" and "1 tag from 1 source" instead of "1 chapters", "1 tags" and "1 sources"
- Statistics: a first reading session under a minute shows its seconds on the year card instead of a dash
- Series page: the library tile says Add, so it no longer reads "Add to libr…" next to the other four tiles
- Updates: with nothing new yet, the page says where new episodes come from instead of a bare "No recent updates"
- Sharing crash logs that fail shows a translatable message instead of a hard-coded English one

### Added
- Universal search shows matching series from your library while you type, before any source is asked
- Universal search, migration search and Home: sources that failed while you were offline are asked again by themselves once the connection is back
- Universal search: each source's row says "Slow lately" or "Often failing" next to its language, the same as Browse
- **Source health**: KuroToon remembers how each source answered your last ten universal searches. Sources that usually answer fast are asked first, so the merged grid fills sooner, and Browse marks a source as "Slow lately" or "Often failing". It's all kept on your phone
- Universal search: the merged grid keeps going as you scroll. Near the end, every source that has more results is asked for its next page and new series join the grid; a source that repeats itself or fails at this point just stops adding, and keeps what it showed
- Copies of a series linked to the same tracker entry (AniList, MyAnimeList and the rest) count as one series even when the sites title them differently, so merged chapters and "Next up, on <source>" find them too
- Universal search: Retry on any source that failed or timed out asks just that source again; the merged grid has Retry all for every failed source at once
- Universal search: once you scroll into the merged grid, sources that answer late add their series to the end instead of reshuffling the covers under your finger. Back at the top, the best matches lead again
- Adding a store from a link (a store website's Add button or a tachiyomi:// link) opens Extensions with its sources once you confirm, instead of leaving you on the store list
- With no extensions yet, Add store opens the add dialog straight away and comes back to Extensions once the store is in, so the list fills without extra steps
- Adding an extension store accepts the link however you copied it: a GitHub page, an add-repo link, a folder or a link without https:// all resolve to the store index. A Paste button fills the field, and a link that fails says whether nothing is there, it isn't a store, or you're offline
- First run no longer needs the system folder picker: storage starts on KuroToon's own folder (no permission), and a folder of your own is one tap away. Settings › Data and storage can switch back to it too
- Onboarding speaks KuroToon: each step has its own heading, storage is two clear choice cards, and the last step goes straight to adding a first source or restoring a KuroToon, Mihon or Tachiyomi backup
- Browse › Tags remembers the last tags you opened and shows them first under Recently opened
- Browse › Tags: every tag your installed sources offer in one searchable page, by most sources or A–Z, with how many sources carry each and your library's tags on top. Tap a tag to browse it on every source; long-press to search titles with it or hide it everywhere

### Changed
- Matching the same series across sources ignores a leading "The" and treats "&" and "and" alike, so "The Beginning After the End" and "Beginning After The End" merge in search, the library and merged chapters
- Releases are signed with one permanent KuroToon key, so future updates install over the app you have. The release workflow stops if the key is missing or the certificate changes. Coming from 0.23.0 or older needs one uninstall (back up first)
- Library checks for new chapters once a day on Wi-Fi by default (it was off), so new episodes turn up without a manual refresh. Settings › Library › Automatic updates sets it back to Never
- App language picker uses rounded Kuro rows with an accent wash on the chosen language
- Hidden series list shows each cover; tap a row to open the series, or Unhide with a tonal pill
- Floating actions (continue reading, add category, pause downloads, migration) are a glowing Kuro pill that folds to its icon while scrolling
- Theme mode is a sliding Kuro segmented choice, and backup create/restore are Kuro tonal buttons, replacing stock segmented buttons
- Snackbars (undo, errors, confirmations) are a dark glass capsule with an accent action on every screen
- Text fields are filled, borderless KuroToon fields that light an accent outline on focus
- Hidden tags use Kuro pills, and extension store and migration source rows use Kuro cards instead of stock chips and elevated cards
- The last stock spinners and progress lines (banners, tracking, about, sound sheet, downloads, series header, web view) use KuroSpinner, KuroProgressBar and a new gliding KuroIndeterminateBar
- Filled, tonal and outlined buttons are KuroToon pills (KuroButton) with a press spring; destructive actions keep a red accent
- Dialog actions and inline text buttons use the KuroToon text button: accent label, pill tint and press spring
- App messages now appear as a KuroToon glass capsule above the bottom bar (and at the top in the reader) instead of the system toast
- The reader's sound sheet (mute, ambience, sleep timer) and the migration options use KuroToon filter pills instead of outlined chips; storage, web page loading and migration progress use the rounded KuroToon progress line
- Checkboxes and radio buttons everywhere (categories, tracker pickers, settings lists, data and backup options) use KuroToon's rounded accent tick and ring-with-dot radio
- Every on/off switch (settings, filters, extension stores, migration options, onboarding) is a KuroToon pill switch with a springy round knob
- Loading spinners across the app (full-screen loads, browse paging, chapter transitions, migration, extension installs) are a KuroToon accent arc with round ends that breathes as it turns
- Every confirmation and choice dialog (delete, migrate, categories, settings lists, extension stores and the rest) is a KuroToon card: rounded ink panel with a faint edge, accent icon disc, bold title and actions in a wrapping row
- Reader: a page still downloading shows an accent ring on a dark glass disc with the percentage inside, instead of the stock spinner
- Reader: the page-failed card stacks Retry and Open on web full width so neither label gets cut off
- Universal search is one merged grid: every source's results fold together, the same series shows once with a ×N badge, exact and prefix title matches come first, and titles already in your library join in. Long-press a cover to pick which source's copy to open. "By source" brings back the row-per-source view, and the choice is remembered
- Universal search filters are KuroToon pills, with a thin accent progress line while sources answer and a summary of how many sources answered or failed
- Reader: the page slider is a slim accent track with a round thumb and no step dots, the page you're on sits in an accent pill (tap it to jump), and previous/next chapter are round glass buttons that match the dock
- Reader: the page counter shown while reading is a dark glass capsule with a thin progress line, instead of outlined text
- Reader: a page that fails to load shows a card with Retry and Open on web; long-pressing a page opens a row of tiles led by Keep panel
- Reader: short messages (crop borders, reading mode, saved, auto-scroll) drop in as a capsule at the top of the page instead of a system toast, and loading the next chapter shows a small spinner capsule instead of a dialog
- Reader: the tap-zone guide uses rounded panels, accent for forward and a light tint for back, with pill labels
- Reading mode and rotation choices are rounded tiles that turn solid when picked; Apply and Revert are KuroToon pills; tick rows and every settings slider use the KuroToon style
- Picking series to migrate uses cover cards with a round check, and the Continue button is a solid accent button
- Reader and library option chips (reading mode, rotation, tap zones, display mode and more) use the same solid crimson pills as the rest of the app
- Selected chapters turn their episode tile into a crimson check, and selected rows everywhere wear a faint accent tint instead of grey
- Source filter choices with a few options show as tappable pills; long lists open from a rounded field. Overflow menus are rounded, lifted cards that drop below their button
- Selecting chapters, updates or library entries brings up a floating dock with labelled actions (Bookmark, Read, Read before, Download, Delete) instead of a bare icon strip; long-press still spells each out in full
- Filter, sort and display sheets drop the stock checkbox lists: each row is a rounded block that tints when on, with a check, cross or arrow mark on the right, and hidden filters are struck through
- Between episodes the reader shows a calm "Up next" card instead of plain text, and dialogs with tabs use the same segmented pill tabs as the rest of the app
- **New look**: Plus Jakarta Sans throughout, a deeper ink-black palette with a brighter crimson accent, and rounder shapes
- The bottom bar is now a floating dock; the current tab sits in a solid crimson pill
- Home: the top pick is a full-bleed artwork card with tags and Read now, popular rows show rank numerals 1–10, and shelf headers are bolder with a pill See all
- Series page: the cover is a large centred poster over a blurred backdrop of itself, with a bigger, heavier title
- Covers in grids are rounder with a faint edge and bolder titles; Updates rows are taller with pill NEW badges
- Section headings across the app are bold and bright, and cards lift off the background with a hairline edge
- Me: the profile card has a crimson spotlight behind your avatar and your numbers count up when the tab opens
- Schedule: the day tabs are a strip of seven day pills; the open day is solid, today is marked, and each shows its count
- Collection: filter pills are solid when on with a count; the item in use glows
- Settings: each group is one rounded card with bold headings
- Empty screens: a softly floating icon on a crimson glow, bolder message, and a solid first action
- Reader dock: buttons squish when pressed and a tool pops when you switch it on
- README: banner, badges, a screen gallery and design tokens
- Series page: each episode starts with a rounded number tile that rings while you're partway through and turns into a check once read; episodes from the last three days carry an UP tag
- Series page: a Newest/Oldest pill above the episode list flips the order in one tap, next to a round filter button
- Browse, Updates and other tabbed screens use a pill track with a thumb that slides as you swipe between tabs
- Reader: the top bar floats as a rounded capsule that matches the bottom dock
- Screen titles in every top bar are bolder and tighter
- Series page: the jump-to-episode button sits beside Start/Resume instead of above it, clear of the download buttons
- **Motion**: covers, cards, tiles and buttons squish when pressed and spring back, Home shelves cascade in, the bottom bar icon pops with a small tilt when you switch tabs, and loading shelves shimmer

### Fixed
- Extensions: the install permission notice was hidden under the tabs as a thin red line when the list loaded first. It's now an Allow installing sources card with an Allow button, always scrolled into view
- Global search found nothing until you pinned a source, because it started on Pinned only. It now starts on All until something is pinned
- TalkBack couldn't read the series page Start/Resume button

## [0.23.0] - 2026-11-11

### Added
- **Up next** leads Home: the series you read last as a large artwork card with its chapter, page and a Resume button
- **Collection** replaces the Kuro Shop: avatars, frames, stickers, badges, themes and effect colours are all free. Tap one to see it large, then Use or Stop using. Stickers can be pinned to your picture or shared in a chat. Packs still import from the top bar
- **One-shots**: a series tagged Oneshot by its source, or with a single chapter and finished, says One-shot on its page, and the library has a One-shots quick filter
- **Merged chapters across sources**: when a series is in your library from more than one source, its page offers one chapter list combined by chapter number, so 1–4 and 9 from one site plus 5–7 and 10 from another read as 1–10. Each chapter opens from the source that has it. See [docs/merged-chapters.md](docs/merged-chapters.md)
- Global search opens with **On several sources**: each series found on two or more sources shown once with a ×N badge
- Global search suggests **tags from every installed source**, merged and deduplicated, filtered as you type. The list updates as soon as you install or remove a source
- **Continue on another source**: when the copy you're reading runs out or skips a chapter that another copy has, the reader offers "Next up, on <source> · Continue" at the end of the chapter
- **Library combines copies**: a series saved from several sources shows once, with a ×N badge, led by the copy you read last. Turn it off in Library settings

### Changed
- Browse: Popular and Latest on each source are soft tinted buttons instead of solid red
- Chapter names that repeat their number, like "Episode 42 (ch. 42)", read as "Episode 42" in the chapter list and reader
- Series page: the Start and Resume button uses the solid accent, the jump-to-chapter button is neutral, unread chapters get a thinner, softer mark
- Updates says Not checked yet instead of Checked Never
- A firmer type scale: semibold titles and tighter large text across the app
- The bottom bar marks the open tab with one soft pill instead of a pill, ring and top line
- Every remaining hard-coded crimson and gold (stats, reader hints, tags, tracking, duplicates, migration, schedule, downloads, onboarding) follows the theme's accent
- Adding a series to the library gives the heart a small pop, without sparks
- The README is text-first, without screenshots
- A calmer look from first run to the reader: one accent colour instead of crimson, purple, blue and gold mixed together; cards without borders or gradients; sentence-case section titles; no glow under the bottom bar
- Home puts your series first: Continue reading, New chapters and Due today come before the featured banner and source rows. Shortcuts and Saved panels start hidden (turn them on in Settings › Appearance)
- Finishing a chapter shows a small card with a check; no confetti, rays or glow
- The Me tab shows a plain letter avatar until you pick one, neutral rows and a Chapters read tile instead of points
- The mascot is out of everyday screens: empty states, tips, onboarding, the crash screen and downloads use simple icons. Kuro's artwork lives on as stickers and avatars in the Collection
- Points, missions, streak chests, achievements and reward toasts are gone from the app
- Cleaner effects: taps use the normal touch ripple only, celebration sparks are smaller and softer, and the background embers are off by default (Settings › Appearance › Background embers)
- Home reads as one page: every shelf shares the same header (icon, title, subtitle, See all) and cover size. Continue reading gains See all
- The old JSON chapter reconciliation tool in the Me tab is replaced by merged chapters

### Fixed
- Opening the Library, or a series saved from two sources, could crash on Android because of a title-matching pattern
- Home could crash when one series topped both the Popular and Latest rows of a source
- An extension search with no match now says that none of your stores lists it (Keiyoushi no longer carries Hitomi) and points to adding a store
- Searching extensions for `hitomi.la` (or any 18+ site) found nothing because adult extensions are hidden by default. The search now says what's hidden and offers Allow 18+, and pasted addresses like `https://www.hitomi.la/` match in both Extensions and Sources
- Kuro labels that didn't match their art (Shy → Manga Time, Kuru legend → Kuro legend)

## [0.22.0] - 2026-11-11

The redesign release: KuroToon's own look across every main screen.

### Redesigned
KuroToon's own look replaces the stock Mihon screens, one at a time:
- Empty screens show a sleeping Kuro instead of a kaomoji
- Updates: a status card with the last check, day headers and NEW badges
- Sources: rounded cards with Popular and Latest pills; language groups under accent headers
- Extensions: cards with rounded icons and one filled Install, Update or Retry pill
- Library: category pills, one-tap quick filters (Unread, Downloaded, Started, Bookmarked), rounded covers with an outline when selected, and list mode as cards
- Me tab: Downloaded only and Incognito as big mode tiles, everything else in grouped cards with colored icons
- Settings: a search bar on top and the categories grouped into Look & read, Content & sources, App & data
- Series page: actions as rounded tiles; unread chapters marked by an accent rail and bolder titles
- History: cards with the cover, a Resume pill and how far you got
- Downloads: cards with a thick rounded progress bar that turns red on errors
- Global search: accent source headers, a See all pill, pulsing cover placeholders while loading and compact error cards
- Reader: the controls float in a rounded dock, and the page slider matches it with the current page in the accent
- Library toolbar: a bold title with an accent count pill
- Series page: tags as pills, and the chapter header gets an accent bar and a read progress bar
- Settings sheets (library display, reader settings and others): segmented pill tabs instead of an underlined tab row
- Categories editor: KuroToon cards with a red delete action
- About: Kuro, the tagline and the version as a pill, above a grouped card
- Downloads: a summary card on top with Kuro, the chapter and series count and live progress for the whole queue
- Migration: the source picker and source filter rows are cards, and each old-to-new pair sits in one card with a crimson arrow
- Tracker search: results are rounded cards with a crimson outline and check on the one you pick

### Fixed
- Search bars put the keyboard away on Enter, and it no longer pops back up after leaving a series opened from the results ([mihon#3124](https://github.com/mihonapp/mihon/issues/3124))
- Chapters hidden by a filter (e.g. Unread) are no longer reported as missing chapters ([mihon#87](https://github.com/mihonapp/mihon/issues/87))
- Adding a series to the library from the reader now links enhanced trackers, like the series page does
- Rotating the screen no longer cancels the sleep timer or stops auto-scroll
- Rotating the screen no longer unmutes the reader's music
- The sound sheet now says when an episode's music couldn't be checked (offline) and offers Retry, instead of showing nothing
- The end-of-series card now actually shows the usual update day (its chapter lookup always failed before)
- Home no longer crashes on launch when your sources start loading their rows before Home finished setting up
- Muting the soundtrack (badge, sheet or sleep timer) fades the music and ambience out instead of cutting them off mid-note
- The screen no longer times out while you study a dense page: the reader stays lit for 3 minutes after your last touch or page turn, then lets the phone sleep
- Jumping with the page slider right after opening a long-strip chapter is no longer pulled back to the saved panel
- Keep reading on the sleep timer's rest card now brings the soundtrack back instead of leaving it muted

### Added
- A KuroToon tip card on Home: Kuro points out one KuroToon-only feature at a time (Keep panel, ambience and sleep timer, episode music, data saver, saved searches, the schedule, tag exclusion, Edit info, the Kuro Shop), with Next tip and Hide tips
- Track many library series at once: select them, then More › Track on…, and each is linked to its closest match ([mihon#2441](https://github.com/mihonapp/mihon/issues/2441))
- Searching inside a source remembers recent queries as one-tap pills ([mihon#1409](https://github.com/mihonapp/mihon/issues/1409))
- Choose which tabs the bottom bar shows (History can be added) and which tab the app opens on ([mihon#2678](https://github.com/mihonapp/mihon/issues/2678))
- Optional single bookmark that follows your progress: finishing a chapter moves the bookmark onto it ([mihon#2386](https://github.com/mihonapp/mihon/issues/2386))
- While selecting series in a source, library series can be checked for new chapters straight away ([mihon#834](https://github.com/mihonapp/mihon/issues/834))
- Mouse wheels and trackpads scroll the long strip smoothly instead of in jumps ([mihon#2328](https://github.com/mihonapp/mihon/issues/2328))
- A notification when a tracker signs you out (expired or revoked sign-in), which opens Tracking settings so progress doesn't silently stop syncing ([mihon#1700](https://github.com/mihonapp/mihon/issues/1700))
- Saved pages can go to any folder you pick, including one on an SD card, in Settings > Reader ([mihon#295](https://github.com/mihonapp/mihon/issues/295))
- Sort installed extensions by name, most recently installed or updated, or language ([mihon#2744](https://github.com/mihonapp/mihon/issues/2744))
- Paged readers can keep a scale type and zoom start just for one series ([mihon#1622](https://github.com/mihonapp/mihon/issues/1622))
- Hide series you never want to see: select them while browsing and tap Hide; they stay out of Browse and Search until unhidden in Settings > Browse ([mihon#2322](https://github.com/mihonapp/mihon/issues/2322))
- Choose the category the library always opens on, in Settings > Library ([mihon#2165](https://github.com/mihonapp/mihon/issues/2165))
- Clear the Updates list from its menu, with Undo; new chapters still appear and cleared ones can be shown again ([mihon#1534](https://github.com/mihonapp/mihon/issues/1534))
- Long strip can use a different side padding in landscape, so sideways pages stop filling the whole screen ([mihon#155](https://github.com/mihonapp/mihon/issues/155))
- A "Recently added" shelf on Home lists what you saved this month, newest first, so a fresh add is easy to find again ([mihon#2529](https://github.com/mihonapp/mihon/issues/2529))
- Staggered downloads: Settings > Downloads > Pause between chapters makes each source download one chapter at a time, waiting up to a minute between them ([mihon#1958](https://github.com/mihonapp/mihon/issues/1958))
- Settings > Library can name local chapters after their files instead of the ComicInfo.xml title, so renaming a file renames the chapter ([mihon#2393](https://github.com/mihonapp/mihon/issues/2393))
- Check only some series for new chapters: select them in the library and pick "Check for new chapters" from the overflow menu ([mihon#2933](https://github.com/mihonapp/mihon/issues/2933))
- Lock zoom for the paged readers too: pages stay fitted, with no pinch or double-tap zoom ([mihon#1397](https://github.com/mihonapp/mihon/issues/1397))
- Incognito categories: tap the glasses on a category in Edit categories, and its series are read without saving history or progress ([mihon#3367](https://github.com/mihonapp/mihon/issues/3367))
- Updates show the scanlator of each new chapter ([mihon#1914](https://github.com/mihonapp/mihon/issues/1914))
- Reading mode per source: tick "Use for every series from …" in the reader's reading mode sheet, and series from that source without their own pick open in it ([mihon#2140](https://github.com/mihonapp/mihon/issues/2140))
- A failed download with some pages saved can be kept as is from its menu in the download queue, so a source that won't serve a page or two no longer blocks the chapter ([mihon#587](https://github.com/mihonapp/mihon/issues/587))
- The series page's Resume button picks a re-read back up at the page you left, even with every chapter read
- Bookmark notes: in the reader's menu, write why a chapter is bookmarked; the note shows under the chapter on the series page ([mihon#1509](https://github.com/mihonapp/mihon/issues/1509))
- Find duplicates also matches copies linked to the same tracker entry, even when their titles differ ([mihon#84](https://github.com/mihonapp/mihon/issues/84))
- Re-reading a finished chapter remembers your page: History and the reader resume there instead of skipping to the next chapter or page 1 ([mihon#698](https://github.com/mihonapp/mihon/issues/698))
- Per-source default category: in a source's menu, choose where series added from it land; used by the series page, browse, history, home and the reader ([mihon#336](https://github.com/mihonapp/mihon/issues/336))
- Turn incognito on or off from the library's overflow menu ([mihon#1577](https://github.com/mihonapp/mihon/issues/1577))
- Series page shows when you last read it, e.g. "12 of 80 read · 3h 20m · last read 2 weeks ago" ([mihon#1123](https://github.com/mihonapp/mihon/issues/1123))
- Smart update can skip only series with 3/5/10/25+ unread chapters instead of any unread ([mihon#2539](https://github.com/mihonapp/mihon/issues/2539))
- Settings → Downloads → Pause when this many are unread: stop auto-downloading new chapters for a series with a big unread backlog ([mihon#122](https://github.com/mihonapp/mihon/issues/122))
- Settings → Data and storage → Remove downloads not in library, with a list of what will go first ([mihon#565](https://github.com/mihonapp/mihon/issues/565))
- In-app list of series that failed to update, grouped by error, with Open, Migrate and Hide; reachable from the error notification and a banner in Updates ([mihon#132](https://github.com/mihonapp/mihon/issues/132))
- Long-press the music badge to open the sound settings; the badge is also easier to hit
- Finishing a chapter of a series you haven't added offers "Add to library" right on the end-of-chapter card, like WEBTOON's Subscribe
- History rows say "Finished" or the page you stopped on, so half-read chapters stand out
- Ongoing series show the day they usually update under the chapter count ("New chapters usually every Tuesday")
- Stop a running library update right from the "Updating library" snackbar in Library and Updates
- Downloads that stopped because the connection dropped (or Wi-Fi went away with Wi-Fi only on) resume by themselves when it's back
- A one-time hint when episode music starts but your media volume is at zero
- The reader opens muted when your phone is on silent or vibrate (turn off in the sound sheet)
- README redesign: a new hero, a twelve-screen tour and a five-app comparison, all from real screenshots of the current build with Webtoons.com, MangaDex and Asura Scans installed
- A jump button on long chapter lists scrolls straight to the chapter you're up to
- Lock zoom in the long strip so a stray two-finger touch never zooms (Settings > Reader or the reading-mode sheet)
- The end of the latest chapter says you're all caught up and which day new chapters usually arrive
- Undo after swiping a chapter to read, unread or bookmarked
- Home's Continue reading cards show the page you stopped on ("Chapter 37 · p. 12")
- Each series remembers the ambience you picked for it in the reader
- Go to page: tap the page number in the reader menu to type the page you want
- Pages and episode music that failed when the connection dropped reload by themselves as soon as you're back online, and timeouts or busy servers get two quiet retries before a Retry button appears
- Resume where you left off (Settings > Reader): Resume opens the last chapter you opened, even after skipping ahead, instead of an earlier unread one
- Your panels on Home: the latest pages you kept from the reader as a poster row; tap one to jump back into its chapter, See all opens the gallery (hide it in Settings > Appearance > Home)
- Ignore repeated volume-key presses (Settings > Reader > Navigation): one page per press on bouncy buttons
- The reader's top bar says how many chapters are left after this one ("Chapter 37 · 13 chapters left")
- The Resume / Start button on a series names the chapter it opens ("Resume · Ch. 37")
- Bedtime warmth (Settings > Reader): pages warm up and dim slightly from 9:30 PM, easing back by 6:30 AM
- Opening a chapter part-way through shows "Picked up on page N" with a Start over button for a second look from the top
- Reader clock and battery: the time and battery level sit next to the page number, since the reader hides the status bar (Settings > Reader > Time and battery)
- Long-strip chapters reopen on the exact panel you left, not the top of a page that can be many screens tall
- Sound overhaul: episode music now plays through ExoPlayer (reliable HLS on every phone), crossfades between tracks, is buffered two panels early so it lands on its panel, retries broken streams with a fresh token, and is cached so downloaded chapters play their music offline. Calls and other apps pause it (and a short alert resumes it), unplugging headphones never blasts the speaker, Bluetooth hiccups recover by themselves, and the volume sliders follow how loud things actually sound. New: Play alongside other apps, a page-turn volume, loading and retry states, and a resume badge after interruptions.
- Edit info on series pages (overflow menu): change the title, author, artist, tags and description; your edits survive every library refresh
- Continue reading home-screen widget: your last-read titles with their chapter, one tap resumes the chapter
- Saved panels: long-press a page and Keep panel to collect favourite pages in a gallery (Me > Saved panels) that jumps straight back to the chapter
- Onboarding: Next on the storage step now opens the folder picker instead of sitting greyed out; friendlier empty Extensions screen
- Data saver (off / on mobile data / always) with a quality slider: pages are shrunk to WebP through the wsrv.nl proxy, with automatic fallback for sites that refuse it
- Reader sleep timer (15/30/45/60 min or end of chapter) in the Sound sheet: stops auto-scroll, mutes the soundtrack and shows a dim "Time to rest" card
- Reader soundtrack: WEBTOON episode music plays in KuroToon, starting and stopping on the same panels as the official app, with a music badge to mute it. Ambience for any chapter (rain, night, fireplace, ocean, focus, or matched to the series' genres), generated on the phone, plus an optional page-turn sound. Open it from the music button in the reader menu.
- Optional daily reading reminder (Settings > Appearance): one quiet notification at your chosen hour, only on days you haven't read yet, with a Continue button straight into your next chapter. Skipped in incognito.
- Native Android app in Kotlin and Jetpack Compose, replacing the web app.
- Home tab with a featured title, popular rows from your sources and Continue reading.
- Universal Search card at the top of Browse.
- Me tab with an editable nickname and your library numbers.
- KuroToon crimson-on-black theme, icon and splash screen.
- Help guides in [`docs/`](docs/).

- Catalogue-aware browsing: each source's own facets (genres, themes, status, type, demographic…)
  appear as tabs above the results, with stackable tags that include or exclude and a row of what
  is applied.
- Kuro Points, daily missions, achievements and the Kuro Shop: earn points by reading and spend them on
  avatars, frames, themes, particle colours, stickers and badges. Items come from packs and you can import
  your own ([format](docs/shop-packs.md)).
- Local chapter reconciliation for series you keep on the device.
- Webtoon detection: manhwa, manhua and webtoons open in long-strip mode unless you picked a mode.
- Series pages take their accent colours from the cover (Settings > Appearance).
- More like this: a Similar button on series pages lists AniList recommendations and searches your
  sources for any of them.
- Reader extras: hands-free auto-scroll, a reading progress orb, a small celebration when you finish a
  chapter, and tap sparks across the app.
- Saved searches per source: keep a query and its tags as a one-tap chip, rename or delete it, and choose
  whether it shows on Home.
- Home rows for saved searches: each pinned search loads as its own row, and See all opens that search.
- Find a source: once you have a handful of sources, type to narrow the list by name or language.
- Recent searches: your last Universal Search queries show as one-tap pills in Browse and on the search
  screen.
- Hidden tags (Settings > Browse): tags you never want to see are excluded from filtered searches and
  Home's saved-search rows, and titles listing them are dropped from results.
- Popular / Latest switch on each Home source row, remembered per source.
- Tags on a series page work from anywhere: they open the series' source filtered by that tag.
- Continue reading launcher shortcut: long-press the app icon to jump back into your last chapter.
- Read progress bars on library covers (Settings > Appearance).
- Reading activity heatmap in Statistics with chapters, active days and streaks.
- Library tag chips: your library's most common genres sit above the shelf; tap to stack them and narrow
  to series that have all of them.
- Tag menu on series pages: Search all sources, or Hide this tag in one tap.
- Series pages show how many chapters you have read and how long you have spent on the series.
- Daily reading goal in Statistics: a ring fills as you read today's chapters, and the reading reminder
  keeps nudging until the goal is met. Meeting it pays Kuro Points once a day and unlocks On target.
- History day headers show that day's chapters and reading time, like "Today · 5 chapters · 42m".
- Time left in chapter: the reader learns your pace and shows "~4 min left" next to the page number,
  ignoring pauses and quick skims (Settings > Reader).
- Your year in reading: a Statistics recap of this year's time, chapters, most-read series, top genres
  and busiest month. Share it as an image.
  and busiest month.
- New chapters row on Home: library series with unread chapters from the last two weeks, with a count.
- "Because you read X" rows on Home, built from the most common tags in your library and searched on a source that has that tag.
- Hidden tags are now managed as chips in Settings > Browse, with one-tap suggestions from your library tags.
- Ready to binge row on Home: finished series in your library that you have not started yet.
- Saved searches on Home work like feeds: titles that are new since the last visit get a NEW badge and a count.
- Pick back up row on Home: series you started that still have chapters left but have not been opened in three weeks.
- Find box in the expanded tag panel when a source offers lots of tags, so a genre can be picked by typing.
- Find duplicates in the Library menu: series saved more than once (matched by title across sources), with the most-read copy first.
- Choose which Home sections show in Settings > Appearance > Hidden on Home.
- Browse a tag on every source: "Browse on all sources" from a series tag, or your library tags in Universal Search, opens one row per source whose catalogue has that tag (its own genre filter, not a title search).
- Covers in Home and tag rows show a bookmark badge when the series is already in your library.
- Updates folds several same-day chapters of one series into a single row with a "+N more" pill to expand it (toggle in the Updates filter sheet).
- Pull down on Home to reload every row. Hiding the "Because you read" section now also skips its searches.
- "Browse on all sources" moves sources with results to the top as they load.
- Release schedule (Updates > clock icon): library series laid out by the weekday they usually update on, worked out from their recent chapter dates, opening on today. An "Out today" row on Home lists today's series.
- Long-press a cover in any Home source, saved-search or "Because you read" row to add it to your library, or remove it if it's already there.
- Hidden categories: Library menu > Hide this category keeps a category's tab out of sight. Show hidden categories brings them back until the app restarts.
- Chapter list inside the reader: tap the list button in the reader menu to jump to any chapter without leaving the reader.
- Group library by: Library menu > Group library by switches the tabs from your categories to one tab per source, one per publishing status, or a single list.
- Source badge: Library settings > Display > Source name shows which source each cover comes from.
- Add several titles at once: in a source, menu > Select several, tap the covers you want, then Add to library.
- Switch extension stores off: each store in Browse > Extensions > menu > Extension stores has a switch that hides its extensions without removing it.
- 18+ extensions are hidden on a fresh install, so the first extension list isn't a wall of adult sources. Turn them on in Settings > Browse > Allowed content warnings.

### Changed
- Bottom navigation: Home, Browse, Library, Updates and Me.
- Everything is private and on-device: no accounts, analytics or crash reporting.
