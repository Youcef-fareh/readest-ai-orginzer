# Development Plan

## 1. Foundation and feasibility

- [x] Generate and verify the Gradle Wrapper.
- [x] Run the shared screen in Kotlin/Wasm and on Windows/JVM.
- [x] Confirm Gradle task names and dependency resolution.
- [ ] Confirm browser PWA install and offline shell behavior.
- [x] Add browser PWA shell manifest and service-worker shell caching.
- [ ] Create a narrow JavaScript reader bridge for the feasibility prototype.
- [x] Evaluate Windows WebView2 and file-system interop.
- [x] Define shared reader command/event protocol.
- [ ] Decide browser storage library compatible with the Wasm target.
- [x] Document the build, run, and packaging commands.

## 2. Core reading MVP

- [x] Create domain models for books, libraries, shelves, and reading progress.
- [x] Implement native file import on Windows.
- [x] Implement Windows folder scanning.
- [x] Implement browser file import handoff and localStorage persistence.
- [x] Implement browser reader handoff and localStorage persistence.
- [x] Integrate Foliate for browser EPUB/PDF/MOBI/FB2/CBZ rendering.
- [x] Create a browser reader route and PWA app-shell entry.
- [x] Add Foliate table-of-contents and navigation support.
- [x] Add Foliate EPUB/PDF rendering and reader search support.
- [x] Add progress and per-book settings.
- [x] Add library search.
- [x] Add a basic reader shell with progress controls.
- [ ] Add paginated and scrolling modes.
- [ ] Add local metadata persistence and in-place Windows book storage.
- [x] Add local metadata persistence.
- [x] Add desktop backup and restore.

## 3. Library and selected formats

- [x] Support TXT, HTML, and Markdown text access locally.
- [ ] Complete MOBI, KF8/AZW3, FB2, CBZ, EPUB, and PDF native integration.
- [x] Support basic TXT, HTML, and Markdown file rendering on Windows.
- [ ] Complete EPUB, PDF, MOBI, KF8/AZW3, FB2, and CBZ rendering.
- [x] Add sorting, search, and custom shelves.
- [ ] Add metadata lookup.
- [ ] Add audiobook and podcast library shelves.
- [ ] Add custom-font and reading-assets import.
- [ ] Keep unsupported or future services behind explicit feature boundaries.

## 4. Reading features

- [x] Add bookmark-level reading progress and in-app annotations.
- [ ] Complete highlights, bookmarks, and notebook workflows.
- [x] Export Moon+-style annotation CSV and JSON.
- [x] Add themes, paginated/scrolled layout, RTL, and e-ink controls.
- [ ] Add reading ruler, paragraph reading, RSVP, and parallel reading.
- [ ] Add full-text search and reading status.

## 5. Audio, dictionaries, and capture

- [ ] Add local dictionary import and Yomitan pack support.
- [ ] Add audiobook playback and paired EPUB/audiobook support.
- [x] Add browser and Windows text-to-speech.
- [ ] Add EPUB 3 Media Overlays.
- [ ] Add synchronized playback controls and offline audio.
- [ ] Add web-page clipping and web-novel chapter import.

## 6. Windows integration

- [ ] Add file associations and command-line file opening.
- [ ] Add native folder scanning and file-open integration.
- [x] Add Windows import, folder scan, and backup/restore dialogs.
- [x] Package MSI and EXE distributions.
- [ ] Add release signing.
- [x] Add update manifest and desktop update checker.
- [ ] Validate a Windows thumbnail-shell implementation without Rust.

## 7. Quality and localization

- [ ] Add keyboard navigation and visible focus.
- [ ] Verify contrast, touch targets, reduced motion, and RTL layout.
- [ ] Localize English, Arabic, and French.
- [ ] Add automated unit, UI, browser, and desktop smoke tests.
- [ ] Add crash/error reporting that does not leak book content or credentials.

## 8. Delivery decision

- [ ] Compare feature coverage and accessibility.
- [ ] Compare performance and PWA/offline limitations.
- [ ] Compare desktop install, update, and file integration.
- [ ] Decide whether to migrate users, maintain both apps, or stop the prototype.

