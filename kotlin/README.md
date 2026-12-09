# Readest Kotlin Prototype

Web/Wasm and Windows desktop prototype built with Kotlin and Compose
Multiplatform.

## Requirements

- JDK 21
- Windows 10/11 for desktop packaging
- Node.js only for JavaScript reader tooling

## Build and run

```powershell
.\gradlew.bat wasmJsBrowserDevelopmentRun
.\gradlew.bat :composeApp:run
```

Builds:

```powershell
.\gradlew.bat :composeApp:wasmJsBrowserDevelopmentExecutableDistribution
.\gradlew.bat :composeApp:packageDistributionForCurrentOS
```

## Implemented prototype features

- Shared Compose library UI for Web/Wasm and Windows
- Windows file import and folder scan
- Book format detection and library search
- Built-in and custom shelves
- Reading progress and in-app annotations
- Desktop JSON persistence
- Desktop backup and restore dialogs
- Basic TXT, HTML, and Markdown text reading on Windows
- PWA manifest and offline app-shell service worker
- Serialized reader command/event protocol
- Foliate browser reader for EPUB, PDF, MOBI, KF8/AZW3, FB2, and CBZ
- Windows command-line file-open support
- Browser localStorage metadata persistence
- Browser Foliate/PWA import handoff
- Browser Web Speech and Windows SAPI read-aloud
- Light/dark themes, paged/scrolled control, and EN/FR/AR selector
- Web-page clipping utility
- Signed-packager and updater metadata boundaries
- Native thumbnail-shell source scaffold
- Sorting, per-book reading settings, RTL and e-ink controls
- Dictionary import boundary and Yomitan-format recognition
- Captured article metadata and Moon+ annotation export

EPUB/PDF, browser IndexedDB/file storage, audio, dictionaries, localization,
app signing/updating, and shell-thumbnail integration require separate
milestones and platform credentials/toolchains.

