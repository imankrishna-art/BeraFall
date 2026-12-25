# Local LLM & STT Models (Verified 2026-12-25)

All links, byte sizes, licenses, and SHA-256 checksums below were fetched directly from the **Hugging Face API** on `2026-12-25` and are wired into `ModelCatalog.kt`.

## Primary Mode Defaults (`ModelCatalog.entries`)

| Mode | Model | Total Size | License | Why |
|---|---|---|---|---|
| **BeraFall Lite** *(Default, 6 GB RAM)* | `Qwen/Qwen2.5-1.5B-Instruct-GGUF` (`qwen2.5-1.5b-instruct-q4_k_m.gguf`) | `1.117 GB` (`1,117,320,736 B`) | Apache-2.0 | Fast, stable JSON tool calling, no `mmproj` required |
| **BeraFall Hybrid** *(Mid-range + on-demand Vision)* | `unsloth/Qwen3.5-2B-GGUF` (`Qwen3.5-2B-Q4_K_M.gguf` + `mmproj-F16.gguf`) | `1.949 GB` (`1,280,835,840 B` + `668,227,264 B`) | Apache-2.0 | Newer 2026 2B multimodal — ~1 GB smaller and faster than Qwen2.5-VL-3B Q3 |
| **BeraFall Vision** *(8 GB+ RAM)* | `ggml-org/Qwen2.5-VL-3B-Instruct-GGUF` (`Qwen2.5-VL-3B-Instruct-Q4_K_M.gguf` + `mmproj-Qwen2.5-VL-3B-Instruct-Q8_0.gguf`) | `2.775 GB` (`1,929,901,056 B` + `844,757,728 B`) | Apache-2.0 | Official `ggml-org` OCR & UI grounding; `Q8_0` mmproj saves ~500 MB vs F16 |

## Verified Alternatives (`ModelCatalog.alternatives`)

### Lite / Small Text & Tiny Vision
- **Qwen3.5-0.8B Q4_K_M** (`0.533 GB`, Apache-2.0) — `+ mmproj-F16` (`0.205 GB`) = `0.738 GB` with vision
  - Main SHA-256: `bd258782e35f7f458f8aced1adc053e6e92e89bc735ba3be89d38a06121dc517`
  - mmproj SHA-256: `56e4c6cfe73b0c82e3e82bc518d7591997e61d81f723fc41a586f4fa69ea2453`
- **Qwen2.5-1.5B-Instruct Q3_K_M** (`0.924 GB`, Apache-2.0) — SHA-256: `58cb5c05ecef48e82961f1a2be6544145ea26136f69dddda4bbbd092f0e4b993`
- **Qwen3-1.7B Q4_K_M** (`1.107 GB`, Apache-2.0) — SHA-256: `b139949c5bd74937ad8ed8c8cf3d9ffb1e99c866c823204dc42c0d91fa181897`
- **Gemma 3 1B-IT Q4_K_M** (`0.806 GB`, Gemma) — SHA-256: `8ccc5cd1f1b3602548715ae25a66ed73fd5dc68a210412eea643eb20eb75a135`
- **Llama 3.2 1B-Instruct Q4_K_M** (`0.808 GB`, Llama 3.2) — SHA-256: `6f85a640a97cf2bf5b8e764087b1e83da0fdb51d7c9fab7d0fece9385611df83`

### Hybrid / Mid-Range
- **SmolVLM2-2.2B-Instruct Q4_K_M + mmproj-Q8_0** (`1.113 GB + 0.593 GB = 1.705 GB`, Apache-2.0)
- **Llama 3.2 3B-Instruct Q4_K_M** (`2.019 GB`, text-only, Llama 3.2)
- **Phi-4-mini-instruct Q4_K_M** (`2.492 GB`, text-only, MIT)
- **Qwen2.5-VL-3B-Instruct Q3_K_M + mmproj-F16** (`1.590 GB + 1.338 GB = 2.929 GB`, Apache-2.0)

### Vision (8–12 GB+ RAM)
- **Qwen3-VL-4B-Instruct Q4_K_M + mmproj-F16** (`2.497 GB + 0.836 GB = 3.333 GB`, Apache-2.0)
- **Qwen3.5-4B Q4_K_M + mmproj-F16** (`2.741 GB + 0.672 GB = 3.413 GB`, Apache-2.0)
- **Gemma 3 4B-IT Q4_K_M + mmproj-F16** (`2.490 GB + 0.851 GB = 3.341 GB`, Gemma)
- **Gemma 4 E2B-IT Q4_K_M + mmproj-F16** (`3.107 GB + 0.986 GB = 4.092 GB`, Apache-2.0)

Full exact direct URLs and SHA-256 checksums live in `app/src/main/java/dev/ankanbera/berafall/data/models/ModelCatalog.kt`.

## SAF Import Storage Warning

Android 11+ `OpenDocument` returns `content://` URIs. Copying a 1.5–3.4 GB file into app-private storage temporarily needs **2× free disk space** (`ModelStorageManager.hasEnoughSpaceForCopy`).
