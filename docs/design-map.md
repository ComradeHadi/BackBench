# Design map

The Google Stitch exports live in `design/` (they are not shipped). Every screen was rebuilt
natively in Compose Multiplatform; no HTML or web views are used. Tokens (colours, type scale,
radii) come from each export's `DESIGN.md` and Tailwind config and are implemented once in
`ui/src/commonMain/kotlin/dev/backbench/ui/theme/`.

## Lecturer (desktop) screens

| Design export | Implemented by | Notes |
|---|---|---|
| `start_session_desktop_app`, `start_session` | `lecturer/screens/StartSessionScreen.kt` | Greeting, configure-session card, room code, notes, interaction toggles, recent sessions with lost-meter sparkline, network readiness, lesson presets. |
| `live_dashboard_desktop_app`, `live_dashboard` | `lecturer/screens/LiveDashboardScreen.kt` | Three resizable panes (`ThreePanes`): class pulse (gauge, 20-min trend, topic), real-time inquiries (Top / Recent / Grouped), hall interactivity. |
| Context menu in `live_dashboard_desktop_app` | `lecturer/components/QuestionWallCards.kt` (`QuestionMenu`) | Opens on right-click or the ⋯ button. |
| `ai_quiz_builder_desktop_app`, `ai_quiz_builder` | `lecturer/screens/QuizBuilderScreen.kt` | Notes panel with drop zone, editable questions (regenerate, edit, reorder, delete, write your own), 20/30/60 s timer. |
| `join_screen_presenter_window_hud`, `join_screen_projector_view` | `lecturer/screens/PresenterScreen.kt` (`JoinPresenter`) | Giant QR (qrose), address, spaced room code, joined count with device icons. |
| HUD in `join_screen_presenter_window_hud` / `quiz_results_presenter_window_hud` | `lecturer/screens/CompactWindows.kt` (`ControlPalette`), hosted by `desktopApp/.../PresenterWindow.kt` | A separate always-on-top window on the laptop screen instead of an overlay on the projector, so students never see it. |
| `quiz_results_presenter_window_hud`, `quiz_results_projector` | `PresenterScreen.kt` (`QuizPresenter`) | Countdown while answering, bars after lock, correct answer and accuracy after reveal, key-takeaway card on demand. |
| `session_summary_desktop_app`, `session_summary` | `lecturer/screens/SessionSummaryScreen.kt` | Stats strip, whole-session timeline with spikes annotated by topic, top questions, quiz breakdown, editable AI recap, send and PDF export. |
| `mini_monitor_desktop_widget` | `CompactWindows.kt` (`MiniMonitor`), hosted by `MiniMonitorWindow.kt` | 320 × 236 undecorated always-on-top window. |
| Window chrome (title bar, toolbar, rail, status bar) | `desktopApp/.../MainWindow.kt`, `lecturer/LecturerApp.kt`, `lecturer/components/LecturerChrome.kt` | Undecorated window with draggable title bar and working window buttons (traffic lights on macOS). |
| Settings (not exported, described in the brief) | `lecturer/screens/SettingsScreen.kt` | AI mode, Ollama, cloud key, network interface, port, defaults, theme. |

## Student (Android, iOS, web) screens

| Design export | Implemented by | Notes |
|---|---|---|
| `join_class` | `student/JoinScreen.kt` | Scan button (Android/iOS), six code boxes, manual host, live-room preview card, private nickname, privacy card. |
| `live_class` | `student/ClassTab.kt` | Now card, pacing signal, "I'm lost" toggle with soft amber glow and auto-reset countdown, ask button, pulse check, ended state. |
| `questions_feed` | `student/QuestionsTab.kt` | Top / Newest / Answered / Mine, AI "classmates asked something similar" band, pending (offline) questions, upvote pills. |
| `ask_question_sheet` | `student/AskSheet.kt` | Modal sheet with 280-char counter and the on-device "looks similar" suggestion (upvote instead / post anyway). |
| `live_quiz` | `student/QuizTakeover.kt` | Full-screen takeover, countdown ring, A–D options, submit, locked-in "31/38 answered", reveal with distribution and explanation; can be minimised to a banner. |
| `post_class_recap` | `student/RecapTab.kt` | Stored on the device; takeaways, answered questions with "you asked this", personal quiz score, gentle follow-up from lost moments. |
| `saved_notes` | `student/SavedNotesScreen.kt` | Opened from the profile button: auto-saved lost moments and private notes, Markdown export (share sheet / clipboard). |
| Reconnecting / ended / rejected states | `student/StudentChrome.kt` (`ConnectionPill`), `ClassTab.kt` (`EndedCard`), `QuestionsTab.kt` (pending cards) | |
| Light and dark themes | `theme/BackbenchColors.kt` | Students default to dark; the presenter is light; the lecturer follows the system or the setting. |

## Deviations and why

| Deviation | Reason |
|---|---|
| Fraunces instead of Newsreader for headings | The brief specifies Fraunces; most Stitch exports reference Newsreader. Both are editorial serifs with similar metrics. |
| Emoji and the ✦ glyph replaced by Material icons (`Lock`, `AutoAwesome`) | The web target cannot render emoji without a bundled emoji font. |
| Amber, coral and emerald *text* on light containers use darker shades (`lostText`, `coralText`, `positiveText`) | The design's `#F2A93B` on `#FDF3E5` is about 1.9:1; WCAG AA needs 4.5:1. Fills and icons keep the original colours. |
| No slide tracker / slide numbers / "Slide sync" / audio stream | The brief rules out slide-software integration; the lecturer sets the current topic instead, and "Running N min" replaces the slide counter. |
| Lecturer avatar and photos omitted | No identities are collected, and the app must work offline without images from a CDN. |
| "Hotspot signal / auditorium range" telemetry replaced by real network facts (interface, address, port, internet not needed) | Those values cannot be measured honestly from a laptop. |
| Control HUD is its own small window rather than an overlay on the projector image | The projector must never show lecturer controls. |
| Launch quiz shortcut is ⌘L, not ⌘Q | ⌘Q quits applications on macOS. |
| "Share with TA" and "Schedule follow-up quiz" actions omitted | Out of scope for an offline, single-laptop product. |
| Saved notes do not include slide snapshots | There are no slides in Backbench. |
