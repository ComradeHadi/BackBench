# Backbench

![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF)
![Compose Multiplatform](https://img.shields.io/badge/Compose%20Multiplatform-1.12.2-4285F4)
![Platforms](https://img.shields.io/badge/platforms-desktop%20%C2%B7%20Android%20%C2%B7%20iOS%20%C2%B7%20web-1F6F5C)
![License: MIT](https://img.shields.io/badge/license-MIT-green)

**A live lecture companion that works without internet.**

The lecturer's laptop hosts the class over the lecture hall's Wi-Fi (or its own hotspot). Students scan
a QR code on the projector and join from whatever they carry: the Android or iOS app, or simply a phone
browser, where the laptop itself serves the web app. They can say "I'm lost" with one tap, ask
questions anonymously and upvote them, answer quizzes, and get a recap afterwards. The lecturer sees a
calm, live picture of the room.

Lecture halls are where students are least likely to raise a hand and most likely to have bad
connectivity. Classroom-response tools usually need accounts, an internet connection and the same app
on every device. Backbench needs a laptop and a Wi-Fi network. Everything stays in the room, and no
student identity ever reaches the lecturer.

> Built for the Kotlin Multiplatform Contest. One Kotlin codebase runs on **desktop (JVM)**,
> **Android**, **iOS** and **the web (Kotlin/Wasm, with a JS fallback)**. The protocol, the rules, and
> every screen of the student app *and* of the lecturer console live in `commonMain`:
> **82% of the production Kotlin code is shared**.

---

## Contents

- [Screenshots](#screenshots)
- [How a lecture works](#how-a-lecture-works)
- [Features](#features)
- [Requirements](#requirements)
- [Setup](#setup)
- [Running each platform](#running-each-platform)
- [Try it in 2 minutes](#try-it-in-2-minutes)
- [Configuration](#configuration)
- [Keyboard shortcuts](#keyboard-shortcuts)
- [AI setup](#ai-setup)
- [Privacy and data](#privacy-and-data)
- [Architecture](#architecture)
- [Code sharing](#code-sharing)
- [Testing and code quality](#testing-and-code-quality)
- [Troubleshooting](#troubleshooting)
- [Project structure](#project-structure)
- [Tech stack](#tech-stack)
- [Contributing](#contributing)
- [License](#license)

## Screenshots

A *CS 204 · Data Structures* lecture with Prof Osman, seen from every platform.

### Desktop (lecturer, macOS / Windows / Linux)

| Live dashboard | Session summary |
|---|---|
| ![Live dashboard with lost index, 20-minute trend, grouped questions and quick actions](docs/screenshots/desktop-live.jpg) | ![Session summary with lost-meter timeline, peaks, top questions and recap draft](docs/screenshots/desktop-summary.jpg) |

| Quiz builder | Start a session |
|---|---|
| ![Quiz builder with questions generated from lecture notes](docs/screenshots/desktop-quiz-builder.jpg) | ![Start session form with network readiness and lesson presets](docs/screenshots/desktop-start.jpg) |

| Settings | Mini monitor and lecturer controls |
|---|---|
| ![Settings with AI mode and network adapter](docs/screenshots/desktop-settings.jpg) | <img src="docs/screenshots/desktop-mini.jpg" alt="Floating mini monitor" width="320"><br><img src="docs/screenshots/desktop-palette.jpg" alt="Lecturer control palette during a quiz" width="320"> |

#### Projector (presenter window)

| Join screen | Live quiz | Results and takeaway |
|---|---|---|
| ![Projector join screen with QR code and room code](docs/screenshots/desktop-presenter.jpg) | ![Projected quiz question with countdown and responses](docs/screenshots/desktop-presenter-quiz.jpg) | ![Projected quiz results with answer distribution and key takeaway](docs/screenshots/desktop-quiz-results.jpg) |

### Web (student, any phone browser, served by the laptop)

| Join from the QR link | Class | Questions |
|---|---|---|
| <img src="docs/screenshots/web-join.png" alt="Web join screen with room code prefilled" width="260"> | <img src="docs/screenshots/web-class.png" alt="Web class screen" width="260"> | <img src="docs/screenshots/web-questions.png" alt="Web questions feed" width="260"> |

### iOS (student)

| Join | Class | "I'm lost" | Questions |
|---|---|---|---|
| <img src="docs/screenshots/ios-join.png" alt="iOS join screen with live room preview" width="200"> | <img src="docs/screenshots/ios-class.png" alt="iOS class screen" width="200"> | <img src="docs/screenshots/ios-lost.png" alt="iOS I'm lost signal active" width="200"> | <img src="docs/screenshots/ios-questions.png" alt="iOS questions feed with similar-question cluster" width="200"> |

### Android (student)

| Join | Class | Questions | Ask, with duplicate detection |
|---|---|---|---|
| <img src="docs/screenshots/android-join.png" alt="Android join screen with live room preview" width="200"> | <img src="docs/screenshots/android-class.png" alt="Android class screen with pacing signal" width="200"> | <img src="docs/screenshots/android-questions.png" alt="Android questions feed" width="200"> | <img src="docs/screenshots/android-ask.png" alt="Android ask sheet suggesting a similar existing question" width="200"> |

### Shared student screens

| Live quiz | Recap |
|---|---|
| <img src="docs/screenshots/student-quiz.png" alt="Student live quiz question" width="260"> | <img src="docs/screenshots/student-recap.png" alt="Student AI recap" width="260"> |

All desktop, web, iOS and Android images are captures of the running apps (the desktop app on macOS, web
in mobile Safari on the iOS Simulator, Android on an API 30 emulator, iOS on an iPhone 16 simulator),
with simulated students filling the room. The two shared student screens are rendered offscreen from the
shared composables by [`ScreenRenderTest`](ui/src/jvmTest/kotlin/dev/backbench/ui/ScreenRenderTest.kt);
run `./gradlew :ui:jvmTest` to regenerate them in `ui/build/screenshots`.

## How a lecture works

1. **Before class.** The lecturer opens Backbench on the laptop, enters the course and lecture title,
   optionally attaches lecture notes (PDF, Markdown or text), and starts the session.
2. **Joining.** A second window (the projector) shows a large QR code, the laptop's address and a
   six-character room code. Students scan the code with their phone camera and the class opens in their
   browser, or they use the Android or iOS app. No accounts, no internet.
3. **During class.** Students tap **I'm lost** when they lose the thread, ask anonymous questions and
   upvote each other's. The lecturer watches a lost meter and a question wall that groups similar
   questions, marks topics as they move on, runs pulse checks and launches quick quizzes.
4. **After class.** The lecturer ends the session and gets a summary: where the class got lost, the top
   questions, quiz results and a recap draft. One click sends the recap to every phone, where students
   keep it offline. The summary can be exported as a PDF.

## Features

### For students (Android, iOS, web)

- **Join in seconds** by scanning the projector QR code (camera app → browser, or the in-app scanner on
  Android and iOS), or by typing the room code and the laptop's address. No sign-up.
- **I'm lost**: one tap, a soft amber glow and "You and 8 others" feedback. The signal resets on its own
  after 3 minutes or when the lecturer moves to a new topic.
- **Anonymous questions** with one-tap upvotes. While you type, an on-device similarity check suggests an
  existing question: **Upvote that instead** or **Post mine anyway**.
- **Works through Wi-Fi dropouts.** Questions and votes made while disconnected are saved
  ("Saved · sends when reconnected") and delivered automatically once the phone reconnects.
- **Pulse checks** (Got it / Kind of / Lost).
- **Full-screen quizzes** with a countdown, a locked-in state ("31/38 answered"), the answer reveal and an
  explanation. Ungraded and anonymous.
- **Recap tab**: the lecturer's recap, questions answered in class (with "You asked this"), your own quiz
  score and a gentle follow-up on the topics where you felt lost. Stored on your device.
- **Saved notes**: private notes plus automatically saved "lost moments", exportable as Markdown.
- Dark theme by default (discreet in a lecture hall), large touch targets, screen-reader labels and
  support for large font sizes.

### For the lecturer (desktop: macOS, Windows, Linux)

- **Start a session** with course, title, first topic and optional notes; the server starts on the local
  network automatically.
- **Live dashboard**: animated semicircular lost meter, 20-minute trend with topic markers, a current-topic
  control, and an anonymous question wall sorted by top votes, recency or AI grouping. Right-click a
  question to mark it answered, pin it to the projector, merge a group, hide it or copy it. Questions can
  be paused.
- **Presenter window** on the second display (projector): join screen with a giant QR code, pinned
  questions, live quiz results and pulse results. A small floating **control palette** stays on the
  laptop screen.
- **Quiz builder**: generate three multiple-choice questions from your notes (drag a PDF onto the
  window), then regenerate, edit, reorder, delete, or write your own. 20, 30 or 60-second timers.
- **Session summary**: a lost-meter timeline for the whole session with the peaks annotated by topic, the
  top questions with their status, per-question quiz accuracy, an editable recap that you **send to every
  phone**, and **PDF export**.
- **Past sessions** are saved on the laptop and can be reopened from the start screen.
- **Mini monitor**: a small always-on-top window that keeps the lost meter and the top question visible
  over full-screen slides.
- **AI assistance** through a local model (Ollama), a cloud model with your own API key, or built-in
  offline heuristics, with automatic fallback. Everything works without AI.
- Integrated title bar, navigation rail, tooltips, keyboard shortcuts and light/dark themes.

## Requirements

| To build or run | You need |
|---|---|
| Everything | **JDK 17 or newer**. Gradle comes with the project (`./gradlew`); nothing else to install. |
| Android app | Android SDK with platform 37 (Android Studio installs it), a device or emulator on Android 8.0+ (API 26). |
| iOS app | A Mac with **Xcode 16+**. Runs on Apple-silicon *and* Intel Macs (see [iOS](#ios)). |
| Web client | Nothing: the desktop app builds and serves it. Students need a recent browser. |
| AI (optional) | [Ollama](https://ollama.com) for local AI, or an OpenAI or Anthropic API key. |

The laptop and the students' phones must be on the **same local network**: the same Wi-Fi, or the phones
connected to the laptop's hotspot. No internet connection is needed.

## Setup

1. **Get the code.**

   ```bash
   git clone <repository-url> backbench
   cd backbench
   ```

2. **Check Java.** `java -version` should report 17 or newer. The Gradle daemon is pinned to JDK 17
   (`gradle/gradle-daemon-jvm.properties`) and Gradle finds an installed JDK 17 on its own; with only a
   newer JDK installed, install JDK 17 too (for example Temurin 17).

3. **Android only: point Gradle at the SDK.** Android Studio does this automatically. From the command
   line, create `local.properties` in the project root:

   ```properties
   sdk.dir=/Users/<you>/Library/Android/sdk
   ```

   (On Windows: `sdk.dir=C\:\\Users\\<you>\\AppData\\Local\\Android\\Sdk`; on Linux usually
   `~/Android/Sdk`.)

4. **Build and run the lecturer app** to check everything works:

   ```bash
   ./gradlew :desktopApp:run
   ```

   The first build downloads dependencies and builds the web client, so it takes several minutes. Later
   runs are much faster.

## Running each platform

### Desktop (lecturer): macOS, Windows, Linux

```bash
./gradlew :desktopApp:run
```

The app starts an HTTP and WebSocket server on port **8080** (or the next free port) on all network
interfaces, and serves the student web client from it.

- **Firewall:** on first start, macOS asks *"Do you want the application to accept incoming network
  connections?"*: click **Allow**. On Windows, allow access on **private networks** in the Defender
  dialog. On Linux, open the port if you run a firewall, for example `sudo ufw allow 8080/tcp`.
- **Several network adapters?** Pick the Wi-Fi or hotspot adapter in **Settings → Network**; the QR code
  uses that address.

Build an installer for the current operating system (`.dmg`, `.msi` or `.deb`, written to
`desktopApp/build/compose/binaries`):

```bash
./gradlew :desktopApp:packageDistributionForCurrentOS
```

### Web (students, no install)

Nothing to set up: the desktop app serves it. Students scan the projector QR code and their browser opens
`http://<laptop-ip>:<port>/?room=<CODE>`. Browsers with WasmGC (Chrome 119+, Safari 18.2+, Firefox 120+)
get the fast Wasm build; older browsers get the JavaScript build automatically.

For web UI development with hot reload, run the development server while a desktop session is running,
open the URL it prints, and type the laptop's address and room code in the join form:

```bash
./gradlew :webApp:wasmJsBrowserDevelopmentRun
```

### Android

```bash
./gradlew :androidApp:installDebug
```

Or open the project in Android Studio and run **androidApp**. In the app, tap **Scan class QR code**
(allow camera access), or type the room code and the laptop address shown on the projector, for example
`192.168.0.12:8080`.

The app allows plain HTTP because it only ever talks to a laptop on the local network, by IP address
(see `androidApp/src/main/res/xml/network_security_config.xml`).

### iOS

1. Open `iosApp/iosApp.xcodeproj` in Xcode 16 or newer.
2. Pick an iPhone simulator, or a connected iPhone.
3. Press **Run**. Xcode's build step calls Gradle to build the shared Kotlin framework; the first build
   takes several minutes.

For a **real iPhone**: add your Apple ID in **Xcode → Settings → Accounts** (a free account works), put
your team ID in `iosApp/Configuration/Config.xcconfig` (`TEAM_ID=`), and turn on **Developer Mode** on the
phone (**Settings → Privacy & Security**). The first time, iOS may ask you to trust the developer under
**Settings → General → VPN & Device Management**.

When joining, iOS asks for **local network** access (tap **Allow**; Backbench cannot reach the laptop
without it) and, for scanning, **camera** access.

**Intel Macs.** Intel Macs run x86_64 simulators, and Compose Multiplatform stopped publishing x86_64 iOS
binaries after version 1.10.3. Backbench has an opt-in `iosX64` target for exactly this case
(`build-logic/src/main/kotlin/IntelSimulator.kt`): it pins only that target to the last Compose (1.10.3),
lifecycle (2.10.0) and qrose (1.1.2) versions that ship x86_64, while every other platform keeps the
current versions. Xcode switches it on automatically when it builds for an x86_64 simulator, so you just
pick an iPhone simulator and press Run. From the command line:

```bash
xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -sdk iphonesimulator -destination 'platform=iOS Simulator,name=iPhone 16' ARCHS=x86_64 CODE_SIGNING_ALLOWED=NO build
```

To build only the Kotlin framework: `./gradlew :ui:linkDebugFrameworkIosSimulatorArm64` on Apple silicon,
or `./gradlew :ui:linkDebugFrameworkIosX64 -Pbackbench.iosX64=true` on Intel.

An iPhone simulator on the same Mac can reach the laptop at `127.0.0.1:<port>`.

## Try it in 2 minutes

1. Run `./gradlew :desktopApp:run`. Fill in a course and a title, optionally attach your lecture notes
   (a PDF, or the sample [docs/demo/recursion-notes.md](docs/demo/recursion-notes.md)), and click
   **Start session**. The presenter window opens with the QR code.
2. Scan the QR code with a phone on the same Wi-Fi: the browser opens and shows the room. Tap
   **Join class**. (No phone handy? **Sessions → Join as student (developer)** opens a student window on
   the laptop that joins over the real network. Open several to simulate a class.)
3. On the phone, tap **I'm lost**: the gauge on the dashboard moves, and other students see
   "You and N others". Mark a new topic on the dashboard and every lost signal resets.
4. Ask *"Why do we need a base case?"*, then on a second device start typing a similar question: Backbench
   suggests upvoting the existing one. A few seconds later the dashboard groups similar questions.
5. In **Quizzes**, click **Generate 3 questions**, edit one, then **Launch quiz**. Every phone shows the
   quiz. Use the control palette: **Stop timer → Reveal answer → Next question**.
6. Click **End session**. The summary shows the timeline with its peaks and a recap draft. Edit it, click
   **Send recap to students**, and open the **Recap** tab on a phone. Export the PDF.

**The airplane-mode demo.** Turn on airplane mode on the laptop, then turn Wi-Fi back on without
connecting to the internet (or start the laptop's hotspot). Do the same on the phones and join the
network. Everything above still works, including AI quizzes with a local Ollama model or Basic mode. Turn
a phone's Wi-Fi off for a moment, ask a question ("Saved · sends when reconnected"), turn it back on, and
watch the question arrive.

## Configuration

### Settings in the app

Open **Settings** in the desktop app's navigation rail:

| Setting | What it does | Default |
|---|---|---|
| AI assistance | Automatic, Local (Ollama), Cloud (API key) or Basic (offline heuristics) | Automatic |
| Ollama address / model | Where Ollama runs and which model to use | `http://localhost:11434`, `llama3.2:3b` |
| Cloud provider / model / API key | OpenAI or Anthropic, an optional model name, and your key | OpenAI, provider default |
| Network | Which network adapter's address goes into the QR code | The Wi-Fi adapter, if found |
| Port | Server port, applied on the next start (the next free port is used if it is taken) | 8080 |
| Session defaults | Your name (shown to students), default course, default quiz timer | Empty, 30 s |
| Appearance | System, light or dark theme | System |

The start screen also has the interaction toggles (lost meter, AI question grouping) and lesson presets.

### Environment variables

| Variable | Purpose |
|---|---|
| `BACKBENCH_AI_KEY` | Cloud AI API key; takes precedence over a key saved in Settings. |
| `BACKBENCH_AUTOSTART` | Starts a session as soon as the desktop app opens, for scripted demos or kiosks. Format: `"Course\|Title\|Lecturer\|Topic\|NotesFile"`; lecturer, topic and notes file are optional. |

Example:

```bash
BACKBENCH_AUTOSTART="CS 204 · Data Structures|Recursion & the Call Stack|Prof Osman|Stack frames|$PWD/docs/demo/recursion-notes.md" ./gradlew :desktopApp:run
```

### Where data is stored

| Where | What |
|---|---|
| `~/.backbench/settings.json` | Desktop settings |
| `~/.backbench/credentials` | Cloud API key, readable only by your user account |
| `~/.backbench/sessions/` | One JSON file per session, saved every few seconds while live |
| Student devices | Device ID, own question IDs, quiz answers, recaps and private notes (app storage on Android and iOS, `localStorage` in the browser) |

## Keyboard shortcuts

⌘ on macOS, Ctrl on Windows and Linux.

| Shortcut | Action |
|---|---|
| ⌘L | Launch the quiz (during a session) |
| ⌘K | Start a pulse check (during a session) |
| ⌘P | Open or close the presenter window |
| ⌘M | Open or close the mini monitor |
| ⌘G | Generate quiz questions |
| ⌘1 / ⌘2 / ⌘3 | Live dashboard / Quizzes / Sessions |
| ⌘, | Settings |

In the presenter window and control palette during a quiz:

| Key | Action |
|---|---|
| Space | Stop the timer → reveal the answer → next question |
| ⌘→ | Next question |
| E | Show or hide the explanation |
| Esc | End the quiz |

Launch quiz is ⌘L rather than ⌘Q because ⌘Q quits applications on macOS.

## AI setup

Backbench always works without AI. A model only improves question grouping, quiz questions and recaps.
The status pill in the title bar shows the active mode, and any request that fails or takes too long
falls back to Basic mode for that request.

| Mode | Setup | Internet |
|---|---|---|
| **Local (recommended)** | Install [Ollama](https://ollama.com), then run `ollama pull llama3.2:3b` (about 2 GB, runs on a laptop CPU). Backbench detects `localhost:11434` automatically. Any installed model works; `qwen2.5:7b` writes better quizzes on a stronger machine. | Only to download the model once |
| **Cloud** | **Settings → AI assistance → Cloud**: choose OpenAI or Anthropic and paste your API key, or set `BACKBENCH_AI_KEY`. | Yes |
| **Basic** | Nothing: built-in similarity grouping, fill-in-the-term quiz questions from your notes, and a structured recap. | No |

AI-generated content is always marked with the violet sparkle styling. Nothing generated reaches students
until the lecturer launches a quiz or sends the recap.

## Privacy and data

- **Anonymous by design.** Students never enter a name for the lecturer. The laptop gives each device a
  random, per-session ID; device IDs are never shown to the lecturer or other students, and questions are
  stored without an author. A student's phone remembers which questions are its own.
- **Quiz answers stay private until the reveal.** Phones do not receive other students' choices or the
  correct answer before the lecturer reveals it.
- **Everything stays in the room.** Traffic goes only between the phones and the laptop on the local
  network. The only exception is Cloud AI mode, which sends notes, questions or summaries to the chosen
  provider; Local and Basic modes never use the internet.
- **Nicknames and notes are local.** The optional nickname, private notes and "lost moments" never leave
  the student's device.

## Architecture

```mermaid
flowchart LR
    subgraph Laptop["Lecturer laptop (desktopApp, JVM)"]
        UI["Lecturer console<br/>:ui commonMain"]
        Host["RoomHost<br/>:server"]
        Reducer1["reduce(state, event)<br/>:core"]
        AI["AiRouter (Koog)<br/>Ollama / cloud / heuristics"]
        Ktor["Ktor CIO server<br/>/ws · /api/room · /"]
        Web["Bundled web client<br/>(Wasm + JS build of :webApp)"]
        UI -- "in-process calls<br/>StateFlow&lt;RoomState&gt;" --> Host
        Host --> Reducer1
        Host <--> AI
        Host <--> Ktor
        Web -. "served as static files" .-> Ktor
    end
    subgraph Phones["Students"]
        A["Android app"]
        I["iOS app"]
        B["Phone browser<br/>(Kotlin/Wasm)"]
        Client[":client RoomClient<br/>+ :ui student screens"]
        Reducer2["reduce(state, event)<br/>:core"]
        A --- Client
        I --- Client
        B --- Client
        Client --> Reducer2
    end
    Ktor <== "WebSocket: snapshot, then batched events (≤ 4/s)" ==> Client
    B -. "GET / (scan QR)" .-> Ktor
```

- **One rulebook.** The room is an immutable `RoomState`; every change is a `RoomEvent` applied by the
  pure `reduce` function in `:core`. The server uses it to decide what happened, and every client uses the
  same function to stay in sync.
- **Server-authoritative.** A joining or reconnecting phone gets a full snapshot, then batched events
  (four flushes per second), which keeps 150 phones in sync without flooding the Wi-Fi.
- **Offline-first students.** Actions go through a persistent outbox with request IDs, are shown
  immediately, and are delivered exactly once after reconnecting with exponential backoff.
- **The laptop serves the web app.** The production Wasm/JS build of `:webApp` is bundled into the desktop
  app by a Gradle dependency, so every run and every installer serves the matching student client.

[docs/decisions.md](docs/decisions.md) explains the reasoning behind each choice, and
[docs/design-map.md](docs/design-map.md) maps every design screen to the code that implements it.

## Code sharing

<!-- generated by scripts/shared-code-stats.main.kts -->
| Module | Source set | Kotlin lines | Shared |
|---|---|---:|:---:|
| `core` | `commonMain` | 1540 | yes |
| `core` | `commonTest` | 775 | test |
| `client` | `androidMain` | 4 | no |
| `client` | `commonMain` | 602 | yes |
| `client` | `commonTest` | 320 | test |
| `client` | `iosMain` | 4 | no |
| `client` | `jvmMain` | 4 | no |
| `client` | `webMain` | 4 | no |
| `ui` | `androidMain` | 117 | no |
| `ui` | `commonMain` | 9398 | yes |
| `ui` | `commonTest` | 43 | test |
| `ui` | `iosMain` | 152 | no |
| `ui` | `jvmMain` | 16 | no |
| `ui` | `jvmTest` | 446 | test |
| `ui` | `webMain` | 17 | no |
| `server` | `main` | 1526 | no |
| `server` | `test` | 687 | test |
| `desktopApp` | `main` | 624 | no |
| `androidApp` | `main` | 28 | no |
| `webApp` | `webMain` | 20 | no |

**Production Kotlin:** 14,056 lines, of which **11,540 are in `commonMain`** (**82.1% shared** across
Android, iOS, desktop and web). The JVM-only `:server` module and the platform entry points make up the
rest. Test Kotlin: 2,271 lines.

Regenerate the table with the [`kotlin` command-line tool](https://kotlinlang.org/docs/command-line.html)
(`brew install kotlin` or `sdk install kotlin`):

```bash
kotlin scripts/shared-code-stats.main.kts
```

`expect`/`actual` is used only where a platform API is unavoidable: the QR scanner (CameraX + ML Kit on
Android, AVFoundation on iOS), the HTTP engine, and handing text to the platform (share sheet, clipboard).

## Testing and code quality

```bash
./gradlew :core:allTests :client:allTests   # shared logic on JVM, Android, JS, Wasm and iOS
./gradlew :server:test                      # Ktor integration, 150-student load test, Koog with mocked responses
./gradlew :ui:jvmTest                       # Compose UI test of the student journey + rendering of every screen
./gradlew ktlintCheck detekt                # official Kotlin code style and code smells, zero warnings
```

Latest local run: **49** `:core` tests and **14** `:client` tests, each passing on JVM, Android (host),
JS and Wasm; **25** server tests, including a 150-student WebSocket load test; **6** UI tests. The iOS
test tasks (`iosSimulatorArm64Test`) need an Apple-silicon Mac.

## Troubleshooting

| Problem | What to do |
|---|---|
| Phones cannot reach the laptop | Check both are on the same network and the firewall allows Backbench. Guest Wi-Fi with "client isolation" blocks device-to-device traffic: use the laptop's hotspot instead. In **Settings → Network**, make sure the QR code uses the Wi-Fi or hotspot adapter, not a VPN or Docker one. |
| "This room is closed" on a phone | The session ended or the desktop app restarted (which creates a new room code). Tap **Leave class** and join with the code on the projector. |
| Port 8080 is busy | Backbench takes the next free port automatically; the projector and QR code always show the right one. |
| The iOS app cannot connect | Allow **local network** access in **Settings → Privacy & Security → Local Network → Backbench**. |
| AI shows "Basic" | Ollama is not running or the model is not installed (`ollama list`), or no cloud key is set. Click **Check again** in Settings after fixing it. |
| A detekt error mentions the Java version | Run Gradle on JDK 17 (installing JDK 17 is enough; the project pins it). |
| Gradle says the yarn lock file changed | Run `./gradlew kotlinUpgradeYarnLock kotlinWasmUpgradeYarnLock` once. |
| `AccessDeniedException` under `build/` | Some build files belong to `root`, usually after running Gradle or the IDE with `sudo`. Take them back with `sudo chown -R "$(whoami)" .` in the project folder, then build again without `sudo`. |
| The first build is slow | Expected: it downloads dependencies and builds the web client and, for iOS, the Kotlin/Native framework. |

## Project structure

```
core/          Protocol, reducer, rules, similarity, heuristic AI, summary (pure Kotlin, all targets)
client/        Student networking: Ktor WebSocket client, outbox, local storage
ui/            BackbenchTheme, components, all student and lecturer screens (Compose Multiplatform)
server/        Embedded Ktor server, room host, Koog AI, PDFBox, persistence (JVM)
desktopApp/    Lecturer app: windows, title bar, shortcuts, composition root (JVM)
androidApp/    Android entry point
webApp/        Browser entry point (Wasm + JS)
iosApp/        Xcode project with a SwiftUI host
build-logic/   Gradle convention plugins (targets, ktlint, detekt, Intel simulator support)
config/        detekt configuration
design/        Design references (not shipped)
docs/          Decision log, design map, screenshots, sample lecture notes, font licenses
scripts/       shared-code-stats.main.kts
```

## Tech stack

Kotlin 2.4.21 · Compose Multiplatform 1.12.2 (Material 3) · Ktor 3.6.1 (CIO server, WebSockets; OkHttp,
Darwin, CIO and JS client engines) · kotlinx.serialization 1.13 · kotlinx.coroutines 1.11 ·
kotlinx-datetime 0.8 · Koog 1.3 (Ollama, OpenAI, Anthropic) · multiplatform-settings 1.3 · qrose 1.3
(QR codes) · CameraX 1.6 + ML Kit barcode scanning · AVFoundation · PDFBox 3.0 · AndroidX lifecycle
2.11 · Gradle 9.9 with a version catalog and convention plugins · ktlint 1.8 · detekt 1.23.

## Contributing

Issues and pull requests are welcome. Before opening a pull request, please run:

```bash
./gradlew ktlintFormat ktlintCheck detekt :core:allTests :client:allTests :server:test :ui:jvmTest
```

Keep new logic in `commonMain` wherever possible, add tests for rule changes in `:core`, and put
user-visible text in `ui/src/commonMain/composeResources/values/strings.xml`.

## License

Backbench is released under the [MIT License](LICENSE).

The bundled fonts, [Fraunces](https://github.com/undercasetype/Fraunces) and
[Inter](https://github.com/rsms/inter), are licensed under the SIL Open Font License 1.1
(see [docs/licenses](docs/licenses)).
