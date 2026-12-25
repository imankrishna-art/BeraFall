# BeraFall Architecture

**Developer:** ANKAN BERA · **Organization:** ANKAN CORPORATION · **Package:** `dev.ankanbera.berafall`

```mermaid
flowchart TD
    Wake["WakeWordForegroundService (Silero VAD -> KWS/micro-STT)"] -->|"Wake word matched"| Overlay["OverlayController (TYPE_ACCESSIBILITY_OVERLAY)"]
    Overlay -->|"Listening..."| STT["SttEngine (A: SpeechRecognizer | B: sherpa-onnx/whisper.cpp)"]
    STT -->|"Command text (bn / 50 languages)"| Agent["AgentOrchestrator (Event-driven Loop)"]
    Agent -->|"Observe"| A11y["BeraFallAccessibilityService (Tree + Optional Screenshot)"]
    A11y -->|"Hides pointer & overlay IDs"| Shot["ScreenshotHelper (API 30+)"]
    Agent -->|"1. Hard Block Check"| Safety["SafetyGuard (isPassword, UPI/Bank, CAPTCHA/OTP/PIN)"]
    Safety -->|"Blocked"| Handover["User Handover Banner"]
    Safety -->|"Allowed"| LLM["LocalLlmEngine (llama.cpp: libllama.so + libmtmd.so)"]
    LLM -->|"GBNF JSON Action"| Confirm{"Send / Delete / Call / Order?"}
    Confirm -->|"Yes"| OverlayConfirm["Overlay Confirm Prompt"]
    Confirm -->|"No"| Exec["ActionExecutor (Tap / Type / Scroll / Open / Highlight)"]
    OverlayConfirm -->|"Approved"| Exec
    Exec -->|"Action done, wait for screen change"| Agent
```

## Module Responsibilities

- `core/config/` — App identity constants (`dev.ankanbera.berafall`) & 50-language list with `বাংলা` first.
- `core/model/` — Typed models for `AssistantMode`, `AgentAction`, `ScreenElement`, `UserSettings`, `HandoverReason`.
- `core/safety/` — Hard-coded safety rules enforced before every LLM call and every executed action.
- `data/settings/` — Preferences DataStore repository (language, mode, custom wake word, STT choice, blocked apps, battery saver).
- `data/models/` — Model catalog (`Lite` / `Hybrid` / `Vision`), `mmproj` pairing, resumable HTTP `Range` downloader, SHA-256 verification, and SAF import with double-storage warning.
- `engine/llm/` — `LocalLlmEngine` contract and `LlamaCppBridge` JNI bindings to `libllama.so` + `libmtmd.so`.
- `engine/voice/` — Dual STT choice (`AndroidSpeechSttEngine` default vs `OfflineWhisperSttEngine` optional) and 2-layer wake word (`Silero VAD` + open-vocab KWS/micro-STT) in `WakeWordForegroundService`.
- `engine/agent/` — Event-driven `AgentOrchestrator`, `ActionExecutor`, and GBNF grammar constraints for reliable small-model JSON tool calls.
- `accessibility/` — `BeraFallAccessibilityService` (event-driven tree observation), `ScreenTreeSerializer` (strips password text), `ScreenshotHelper` (hides overlay/pointer before capture, handles `FLAG_SECURE`).
- `overlay/` — `TYPE_ACCESSIBILITY_OVERLAY` draggable floating bubble, emergency Stop/Cancel button, confirm prompt, glowing Sky Blue pointer, and `"দেখিয়ে দাও"` circular highlight.
- `ui/` — `BeraFall Sky` Material 3 theme (`#FFFFFF` + `#2196F3`, `20dp` rounded cards) and 5 screens (`Welcome`, `Permissions`, `ChooseMode`, `Home`, `Settings`).

## Explicit Non-Goals (Clean-room & Security)

- No code editor, terminal, Ubuntu/PRoot runtime, Git, or Build & Run.
- No cloud LLM API keys, no telemetry backend, no ads, no billing SDK.
- No image generation.
- No `READ_SMS`, `BIND_NOTIFICATION_LISTENER_SERVICE`, `SYSTEM_ALERT_WINDOW`, `MANAGE_EXTERNAL_STORAGE`, or `REQUEST_INSTALL_PACKAGES`.
