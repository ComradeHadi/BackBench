# Decision log

Short records of the choices that shaped Backbench: what was decided, why, and what else was
considered. Each entry is written so it can be explained to a judge in a minute.

## 1. One shared reducer for the server and every client

**Decision.** The room is an immutable `RoomState`. Everything that happens is a `RoomEvent`.
A single pure function, `reduce(state, event)` in `:core`, is the rulebook. The laptop runs it to
decide the truth; Android, iOS, the browser and the desktop lecturer view run the very same
function to stay in sync.

**Why.** There is exactly one implementation of "one vote per student", "a new topic resets the
lost signals" or "answers lock when the timer ends". It is tested once in `commonTest` and those
tests run on JVM, Android, JS, Wasm (and iOS in CI). Clients can apply events optimistically
without any risk of disagreeing with the server.

**Alternatives.** Sending full state on every change (simple, but 150 phones × large JSON several
times per second floods the Wi-Fi); separate server and client models (duplicated rules that drift
apart).

## 2. The server is authoritative; clients get a snapshot, then events

**Decision.** On connect (and every reconnect) a student receives `Welcome(memberId, state)`.
After that the server sends batches of events. A client that reconnects never replays history: it
simply gets a fresh snapshot.

**Why.** Reconnect logic becomes trivial and correct. Events carry their own timestamps so the
reducer stays pure.

## 3. Broadcasts are batched four times per second

**Decision.** Events are queued and flushed every 250 ms as one `Events` message per client. Each
connection remembers the revision of its snapshot so events already contained in it are skipped.

**Why.** When a whole class taps "I'm lost" at once, 150 × 150 individual messages would be sent.
Batching bounds the rate to 4 messages per second per phone while every client still applies every
event in order. A phone that falls 256 messages behind is disconnected and resyncs from a snapshot.

## 4. Anonymity by construction

**Decision.** Device IDs exist only inside the server's `MemberRegistry`. The room only knows a
random per-session `MemberId`. Questions never store their author: a student's own question IDs are
remembered only on their phone (from the server's acknowledgement).

**Why.** The lecturer UI cannot show an identity it never receives. Students can still see
"you asked this" and cannot vote twice.

## 5. Quiz answers are redacted until the reveal

**Decision.** `StudentRedaction` strips the chosen option from `QuizAnswered` events and snapshots
sent to students, and the correct answer only leaves the laptop in `QuizRevealed`.

**Why.** Otherwise a curious student could read the class distribution, or the answer, off the
WebSocket.

## 6. Outbox with request IDs (offline-first student actions)

**Decision.** Every student action is a `ClientMessage.Request` with a random `requestId`, stored
in a persistent outbox (`multiplatform-settings`) until the server acknowledges it. The server
remembers processed IDs per member and acknowledges duplicates without applying them again.

**Why.** A question typed in a Wi-Fi dead spot is never lost and never posted twice. Only the
latest "I'm lost" toggle and the latest vote per question are kept, because older ones are
superseded anyway.

## 7. Exponential backoff with jitter and a watchdog

**Decision.** Reconnects wait 0.5 s, 1 s, 2 s, … up to 15 s, ±20 % jitter. The server sends a
timeline sample (or an empty heartbeat after the session ends) every 10 s, so a client that hears
nothing for 30 s recycles the connection.

**Why.** Phones in lecture halls lose Wi-Fi silently. Jitter avoids 150 phones reconnecting in
lock-step after the access point hiccups.

## 8. Modules

| Module | What | Why separate |
|---|---|---|
| `:core` | Protocol, reducer, rules, text similarity, heuristic AI, summary maths, host interfaces | Pure Kotlin, no UI, tested on every target. |
| `:client` | Ktor WebSocket client, outbox, local storage | Shared by all three student platforms; testable without UI. |
| `:ui` | Theme, components, **all** student and lecturer screens and state holders | The lecturer screens live in `commonMain` too, so they count as shared code and could run on a tablet later. Only window management is desktop-specific. |
| `:server` | Ktor server, room host, Koog AI, PDFBox, persistence | JVM-only libraries stay out of the shared modules. |
| `:desktopApp`, `:androidApp`, `:webApp`, `iosApp` | Thin entry points | Contain only what a platform must provide. |

The Android app is a separate module because AGP 9's `com.android.kotlin.multiplatform.library`
plugin is for libraries; applications use `com.android.application`, as in the current JetBrains wizard.

## 9. Dependency injection: plain constructor injection

**Decision.** No DI framework. Each platform has a tiny composition root
(`DesktopGraph`, `studentDependencies(...)`) that constructs objects and passes them in.

**Why.** The graph is small (about ten objects), compile-time checked, works identically on
Wasm/iOS/Android, and is easy to explain. Koin would add a dependency and runtime lookups for no
real benefit at this size.

## 10. Haptics through Compose's `LocalHapticFeedback` instead of expect/actual

**Decision.** The single soft confirmation on "I'm lost" uses
`LocalHapticFeedback.current.performHapticFeedback(HapticFeedbackType.Confirm)` in common code.

**Why.** Compose Multiplatform already provides this abstraction on every platform, so an
expect/actual would only duplicate it. expect/actual is used where no common API exists: the QR
scanner (CameraX + ML Kit on Android, AVFoundation on iOS) and the share/clipboard exporter.

## 11. QR scanning: CameraX + ML Kit (bundled) and AVFoundation

**Decision.** Platform scanners behind one `QrScannerView` expect function. ML Kit's *bundled*
barcode model is used so scanning works without Google Play services downloading anything.

**Why.** Well maintained, offline, no extra KMP library to trust. The browser client does not scan
in-app: students open it by scanning the projector QR code with the phone's camera app.

## 12. QR generation: qrose

**Decision.** `io.github.alexzhirkevich:qrose` renders the join QR code as a Compose `Painter`.
It supports every target of `:ui` (Android, iOS, JVM, JS, Wasm), so the presenter screen stays in
`commonMain`.

## 13. Web: Wasm with a JS fallback

**Decision.** `:webApp` builds both `wasmJs` and `js`, combined with Compose's
`composeCompatibilityBrowserDistribution`. Browsers with WasmGC get Wasm; older ones get JS.
JS uses whole-program output so dead code (for example unused Material icons) is removed.

**Why.** Students bring whatever phone they own. The web client derives the laptop address from
`window.location` and the room code from `?room=` in the QR link, so it needs no configuration.

## 14. The web client is a build artifact of the desktop app

**Decision.** `:webApp` exposes its production distribution as a Gradle consumable configuration;
`:desktopApp` resolves it and syncs it into `resources/web`. `:server` serves it with
`application/wasm`, ETags and `Cache-Control: no-cache`.

**Why.** `./gradlew :desktopApp:run` and every packaged installer always serve the matching web
client, with no copy step to forget. `no-cache` + ETag means phones revalidate cheaply and never run
a stale build (the file names are not content-hashed).

## 15. AI: Koog behind shared interfaces, with three modes and automatic fallback

**Decision.** `:core` defines `QuestionClusterer`, `QuizGenerator` and `RecapWriter` with pure
Kotlin heuristic implementations. `:server` implements them with Koog
(`executeStructured` with `@Serializable` + `@LLMDescription` schemas). `AiRouter` picks
Local (Ollama) → Cloud (own key) → Basic and wraps each call in a timeout; any error or timeout
falls back to Basic for that call and is shown in the status pill.

**Timeouts.** Clustering 10 s (it runs in the background), quiz generation 45 s and recap 30 s
(a small local model on a laptop CPU needs that long for three questions; the UI shows progress
and stays usable).

**Validation.** Generated quiz questions are repaired (letter prefixes stripped, extra options
dropped) and validated (prompt, exactly four distinct options, one correct index); if too few
survive the model is asked again once. Cluster output referencing unknown or reused question
numbers is dropped.

**Debounce.** Re-clustering runs 5 s after the set of open questions stops changing, never on
every message.

## 16. Cloud API key storage

**Decision.** The key is stored in `~/.backbench/credentials` with POSIX mode `600` (owner-only),
or taken from the `BACKBENCH_AI_KEY` environment variable. It is never logged, never sent to
students and never shown in the UI after saving.

**Alternatives.** OS keychains (no cross-platform JVM API without extra native dependencies).

## 17. Persistence

**Decision.** Desktop: one JSON file per session in `~/.backbench/sessions`, written atomically
(temp file + rename) and autosaved every 5 s while live. Students: `multiplatform-settings`
(SharedPreferences, NSUserDefaults, `localStorage`, Java preferences).

## 18. Code style and static analysis

**Decision.** `kotlin.code.style=official`, ktlint (IntelliJ IDEA code style, which implements the
Kotlin coding conventions) and detekt with the default rules plus small Compose-specific
adjustments (`@Composable` functions are PascalCase and may have long parameter lists). Both run in
CI. detekt 1.23.8 embeds Kotlin 2.0, so its private classpath is pinned to that version, and the
Gradle daemon is pinned to JDK 17 via Gradle's daemon JVM criteria (detekt 1.23 cannot parse
JDK 25 version strings).

## 19. Fonts

**Decision.** Fraunces (headings) and Inter (UI) are bundled as Compose resources. They were
instanced from the Google Fonts variable fonts to static weights and subset to Latin with
fontTools, about 35–55 KB per file, so the web client stays small and works offline. The emoji in
the designs (lock, sparkle) are replaced with Material icons because the web target has no emoji
font.

## 20. Keyboard shortcuts

**Decision.** ⌘ on macOS, Ctrl elsewhere. Launch quiz is ⌘L rather than the ⌘Q shown in the
mock-ups, because ⌘Q quits applications on macOS. In the control palette, Space advances the quiz
(stop timer → reveal → next), E toggles the explanation and Esc ends the quiz.

## 21. iOS simulator architecture

**Decision.** The default iOS targets are `iosArm64` and `iosSimulatorArm64`. An opt-in `iosX64`
target (`-Pbackbench.iosX64=true`, enabled automatically by the Xcode build step for x86_64
simulators) supports Intel Macs.

**Why.** Compose Multiplatform stopped publishing x86_64 iOS artifacts after 1.10.3, and lifecycle
and qrose followed. Instead of downgrading the whole project, only the Intel-simulator dependency
configurations are pinned to the last versions that still ship x86_64 binaries
(`build-logic/src/main/kotlin/IntelSimulator.kt`); Android, desktop, web, iOS devices and Apple-silicon
simulators keep the current versions. Kotlin's `embedAndSignAppleFrameworkForXcode` no longer maps
the x86_64 simulator architecture, so for that case the Xcode build step links the framework and copies
the Compose resources itself.
