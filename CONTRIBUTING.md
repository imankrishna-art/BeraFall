# Contributing to BeraFall

Thank you for contributing to **BeraFall** (MIT License, ANKAN BERA / ANKAN CORPORATION).

## Principles

1. **Clean-room only:** Do not submit decompiled code or assets copied from proprietary or unrelated apps.
2. **Privacy & Safety first:** Never weaken `SafetyGuard` (`isPassword()`, UPI/banking blocklist, CAPTCHA/OTP handover, or Send/Delete/Call/Order confirmation). Never add `READ_SMS`, `NotificationListener`, or analytics/telemetry SDKs.
3. **Offline-first:** Do not add CDN fonts or mandatory cloud APIs.
4. **Bengali-first UX:** Keep Bengali (`values-bn/strings.xml`) and English (`values/strings.xml`) strings in sync.
5. **No large binaries in git:** Do not commit `.gguf`, `.onnx`, `.bin`, or `.so` prebuilts. Document download URLs and SHA-256 checksums in `docs/MODELS.md`.

## Commit Style

Use concise Conventional Commits (`feat:`, `fix:`, `docs:`, `refactor:`, `test:`).
