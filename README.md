# BeraFall

**Open-Source On-Device AI Phone Assistant (Android)**
**Developer:** ANKAN BERA · **Organization:** ANKAN CORPORATION
**Package:** `dev.ankanbera.berafall` · **License:** MIT

BeraFall is a 100% local, privacy-first Android assistant built from scratch with Kotlin, Jetpack Compose, `TYPE_ACCESSIBILITY_OVERLAY`, and `llama.cpp`. No API key, no cloud backend, no code editor, no terminal, and no Ubuntu runtime — just a calm voice-triggered phone assistant with **Bengali (`বাংলা`)** first.

## Key Features

- **50 Languages (`বাংলা` default & first)** — voice listening (STT) focused; no spoken TTS required.
- **3 Local LLM Modes (`llama.cpp`: `libllama.so` + `libmtmd.so`)**
  1. **BeraFall Lite (Default for 6 GB RAM):** `Qwen2.5-1.5B-Instruct` (`Q3_K_M` ~0.8 GB / `Q4_K_M` ~1.0 GB) — Accessibility-only, no `mmproj` needed.
  2. **BeraFall Hybrid:** `Qwen2.5-VL-3B-Instruct` `Q3_K_M` + `mmproj` (~2.2–2.9 GB) — Accessibility + on-demand screenshot.
  3. **BeraFall Vision (8 GB+ RAM):** `Qwen2.5-VL-3B-Instruct` `Q4_K_M` + `mmproj` (~2.6–3.2 GB) — Event-driven vision + accessibility.
- **User-Choice STT (Settings):**
  - **Option A (Default, 0 MB):** Android built-in `SpeechRecognizer` (`bn-BD` / `bn-IN`; offline when phone offline pack is installed).
  - **Option B (Optional, ~240–480 MB):** `sherpa-onnx` / `whisper.cpp` 100% offline pack.
- **Customizable Wake Word (2-Layer Battery Saver):**
  - Default: `"BeraFall"` (customizable to `"Nova"`, `"Jarvis"`, `"Bera"`, `"Hey Bera"`, etc.).
  - Layer 1: `Silero VAD` (~2 MB ultra-low battery gate) → Layer 2: Open-vocabulary KWS / micro-STT.
  - Strictly local: non-wake audio buffers are discarded immediately and never uploaded.
- **Floating Overlay, Pointer & Highlight (`TYPE_ACCESSIBILITY_OVERLAY`):**
  - Draggable bubble with Mic icon + `"Listening..."`, live action pill (`"WhatsApp খুলছি..."`), glowing Sky Blue cursor, `"দেখিয়ে দাও"` highlight ring.
  - Auto-hides pointer/highlight before `takeScreenshot()` so the model never confuses its own cursor for a button.
  - Always-available **Emergency Stop / Cancel** button + **Confirm** step before `Send` / `Delete` / `Call` / `Order`.
- **Hard-Coded Safety & User Handover (`SafetyGuard`):**
  - Never reads or types into `isPassword` fields.
  - Blocks UPI, Banking, and Password Manager apps.
  - Requests **NO** `READ_SMS`, **NO** `BIND_NOTIFICATION_LISTENER_SERVICE`, **NO** `SYSTEM_ALERT_WINDOW`, **NO** `MANAGE_EXTERNAL_STORAGE`.
  - Auto-pauses on `CAPTCHA`, `Verify you are human`, `UPI PIN`, or `OTP` and hands control back: *"ভাই, এটা তুমি নিজে করো, আমি করবো না।"*
- **Design System:** `BeraFall Sky` (`#FFFFFF` + `#2196F3`, `20dp` rounded cards) with offline bundled TTF fonts (`Alata`, `Instrument Sans`, `Spline Sans Mono`, `Noto Sans Bengali`).

## Realistic Scope (v1)

- Great for: Opening apps, Chrome forms, WhatsApp drafts (with confirmation before send), Settings toggles, basic Snapseed/CapCut actions & filters.
- Not promised in v1: Frame-accurate CapCut timeline scrubbing, fine Snapseed slider precision, or image generation.

## Quick Layout

See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md), [docs/MODELS.md](docs/MODELS.md), and [docs/FONTS_AND_ASSETS.md](docs/FONTS_AND_ASSETS.md).

## Status

Initial **clean-room Android project structure & typed architecture scaffold**. Next phases wire up:
1. Bundled offline TTF fonts + `llama.cpp` / `mtmd` CMake submodule
2. Resumable model downloader + SAF import
3. `BeraFallAccessibilityService` + `TYPE_ACCESSIBILITY_OVERLAY` floating bubble/pointer
4. `SafetyGuard` + confirmation flows + `AgentOrchestrator`
5. `Silero VAD` + KWS wake word & `SpeechRecognizer` / `sherpa-onnx` STT

## Credits & License

Built from scratch by **ANKAN BERA** at **ANKAN CORPORATION**. Released under the [MIT License](LICENSE).
