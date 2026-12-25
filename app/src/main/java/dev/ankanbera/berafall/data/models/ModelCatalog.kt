package dev.ankanbera.berafall.data.models

import dev.ankanbera.berafall.core.model.AssistantMode

data class ModelFileSpec(
    val fileName: String,
    val downloadUrl: String,
    val expectedSha256: String,
    val approxBytes: Long
)

data class ModePackageSpec(
    val mode: AssistantMode,
    val displayName: String,
    val license: String,
    val note: String,
    val mainModel: ModelFileSpec,
    val mmproj: ModelFileSpec?
) {
    val totalBytes: Long get() = mainModel.approxBytes + (mmproj?.approxBytes ?: 0L)
}

/**
 * Verified Hugging Face GGUF download links, exact byte sizes, and SHA-256 checksums
 * queried live from the Hugging Face API on 2026-12-25.
 */
object ModelCatalog {

    val entries: Map<AssistantMode, ModePackageSpec> = mapOf(
        // DEFAULT for 6 GB RAM phones: fast, Apache-2.0, strong JSON/tool calling, no mmproj needed.
        AssistantMode.LITE to ModePackageSpec(
            mode = AssistantMode.LITE,
            displayName = "Qwen2.5-1.5B-Instruct (Q4_K_M)",
            license = "Apache-2.0",
            note = "6 GB ফোনে খুব দ্রুত চলে, JSON টুল-কলিং স্থিতিশীল, mmproj লাগে না।",
            mainModel = ModelFileSpec(
                fileName = "qwen2.5-1.5b-instruct-q4_k_m.gguf",
                downloadUrl = "https://huggingface.co/Qwen/Qwen2.5-1.5B-Instruct-GGUF/resolve/main/qwen2.5-1.5b-instruct-q4_k_m.gguf",
                expectedSha256 = "6a1a2eb6d15622bf3c96857206351ba97e1af16c30d7a74ee38970e434e9407e",
                approxBytes = 1_117_320_736L
            ),
            mmproj = null
        ),

        // Mid-range Hybrid: Qwen3.5-2B is newer, smaller & faster than Qwen2.5-VL-3B Q3_K_M and natively multimodal.
        AssistantMode.HYBRID to ModePackageSpec(
            mode = AssistantMode.HYBRID,
            displayName = "Qwen3.5-2B (Q4_K_M) + mmproj-F16",
            license = "Apache-2.0",
            note = "২০২৬-এর আধুনিক 2B মাল্টিমোডাল — Qwen2.5-VL-3B Q3-এর চেয়ে প্রায় ১ GB ছোট ও দ্রুত।",
            mainModel = ModelFileSpec(
                fileName = "Qwen3.5-2B-Q4_K_M.gguf",
                downloadUrl = "https://huggingface.co/unsloth/Qwen3.5-2B-GGUF/resolve/main/Qwen3.5-2B-Q4_K_M.gguf",
                expectedSha256 = "aaf42c8b7c3cab2bf3d69c355048d4a0ee9973d48f16c731c0520ee914699223",
                approxBytes = 1_280_835_840L
            ),
            mmproj = ModelFileSpec(
                fileName = "mmproj-F16.gguf",
                downloadUrl = "https://huggingface.co/unsloth/Qwen3.5-2B-GGUF/resolve/main/mmproj-F16.gguf",
                expectedSha256 = "7035e9cb8d7c6a9681d07eef9a364783e86ea4cd73faab2eabb4f43a101830c7",
                approxBytes = 668_227_264L
            )
        ),

        // 8 GB+ Vision flagship: official ggml-org Qwen2.5-VL-3B + smaller Q8_0 mmproj (saves ~500 MB vs F16).
        AssistantMode.VISION to ModePackageSpec(
            mode = AssistantMode.VISION,
            displayName = "Qwen2.5-VL-3B-Instruct (Q4_K_M) + mmproj-Q8_0",
            license = "Apache-2.0",
            note = "অফিসিয়াল ggml-org OCR ও UI grounding-এ পরীক্ষিত সেরা, Q8_0 mmproj থাকায় ~500 MB সাশ্রয়।",
            mainModel = ModelFileSpec(
                fileName = "Qwen2.5-VL-3B-Instruct-Q4_K_M.gguf",
                downloadUrl = "https://huggingface.co/ggml-org/Qwen2.5-VL-3B-Instruct-GGUF/resolve/main/Qwen2.5-VL-3B-Instruct-Q4_K_M.gguf",
                expectedSha256 = "d02fe9b69ad8cadbbd228e387667af66612c44bed29ffc8eb1e7caf9ac486c12",
                approxBytes = 1_929_901_056L
            ),
            mmproj = ModelFileSpec(
                fileName = "mmproj-Qwen2.5-VL-3B-Instruct-Q8_0.gguf",
                downloadUrl = "https://huggingface.co/ggml-org/Qwen2.5-VL-3B-Instruct-GGUF/resolve/main/mmproj-Qwen2.5-VL-3B-Instruct-Q8_0.gguf",
                expectedSha256 = "980c9b2f78c04e6cff93d277ada09e768394f112d75db3b4e9dea8a69f9fb904",
                approxBytes = 844_757_728L
            )
        )
    )

    /**
     * Verified alternative options across Qwen, Gemma, Llama, Phi, and SmolVLM2 families.
     */
    val alternatives: List<ModePackageSpec> = listOf(
        // Lite / ultra-small alternatives
        ModePackageSpec(
            mode = AssistantMode.LITE,
            displayName = "Qwen3.5-0.8B (Q4_K_M) + optional mmproj-F16",
            license = "Apache-2.0",
            note = "সবচেয়ে হালকা — শুধু টেক্সট 0.53 GB, ভিশনসহ মাত্র 0.74 GB (লো-এন্ড ফোনের জন্য)।",
            mainModel = ModelFileSpec(
                fileName = "Qwen3.5-0.8B-Q4_K_M.gguf",
                downloadUrl = "https://huggingface.co/unsloth/Qwen3.5-0.8B-GGUF/resolve/main/Qwen3.5-0.8B-Q4_K_M.gguf",
                expectedSha256 = "bd258782e35f7f458f8aced1adc053e6e92e89bc735ba3be89d38a06121dc517",
                approxBytes = 532_517_120L
            ),
            mmproj = ModelFileSpec(
                fileName = "mmproj-Qwen3.5-0.8B-F16.gguf",
                downloadUrl = "https://huggingface.co/unsloth/Qwen3.5-0.8B-GGUF/resolve/main/mmproj-F16.gguf",
                expectedSha256 = "56e4c6cfe73b0c82e3e82bc518d7591997e61d81f723fc41a586f4fa69ea2453",
                approxBytes = 204_987_232L
            )
        ),
        ModePackageSpec(
            mode = AssistantMode.LITE,
            displayName = "Qwen2.5-1.5B-Instruct (Q3_K_M)",
            license = "Apache-2.0",
            note = "সবচেয়ে কম স্টোরেজ Qwen2.5 (0.92 GB) — পুরোনো বা কম RAM ফোনের জন্য।",
            mainModel = ModelFileSpec(
                fileName = "qwen2.5-1.5b-instruct-q3_k_m.gguf",
                downloadUrl = "https://huggingface.co/Qwen/Qwen2.5-1.5B-Instruct-GGUF/resolve/main/qwen2.5-1.5b-instruct-q3_k_m.gguf",
                expectedSha256 = "58cb5c05ecef48e82961f1a2be6544145ea26136f69dddda4bbbd092f0e4b993",
                approxBytes = 924_455_968L
            ),
            mmproj = null
        ),
        ModePackageSpec(
            mode = AssistantMode.LITE,
            displayName = "Qwen3-1.7B (Q4_K_M)",
            license = "Apache-2.0",
            note = "Qwen2.5-1.5B-এর চেয়ে স্মার্ট রিজনিং ও বাংলা বোঝার ক্ষমতা ভালো, সাইজ প্রায় সমান (1.11 GB)।",
            mainModel = ModelFileSpec(
                fileName = "Qwen3-1.7B-Q4_K_M.gguf",
                downloadUrl = "https://huggingface.co/unsloth/Qwen3-1.7B-GGUF/resolve/main/Qwen3-1.7B-Q4_K_M.gguf",
                expectedSha256 = "b139949c5bd74937ad8ed8c8cf3d9ffb1e99c866c823204dc42c0d91fa181897",
                approxBytes = 1_107_409_472L
            ),
            mmproj = null
        ),
        ModePackageSpec(
            mode = AssistantMode.LITE,
            displayName = "Gemma 3 1B-IT (Q4_K_M)",
            license = "Gemma",
            note = "Google-এর অতি হালকা বহুভাষিক টেক্সট মডেল (0.81 GB)।",
            mainModel = ModelFileSpec(
                fileName = "gemma-3-1b-it-Q4_K_M.gguf",
                downloadUrl = "https://huggingface.co/ggml-org/gemma-3-1b-it-GGUF/resolve/main/gemma-3-1b-it-Q4_K_M.gguf",
                expectedSha256 = "8ccc5cd1f1b3602548715ae25a66ed73fd5dc68a210412eea643eb20eb75a135",
                approxBytes = 806_058_240L
            ),
            mmproj = null
        ),
        ModePackageSpec(
            mode = AssistantMode.LITE,
            displayName = "Llama 3.2 1B-Instruct (Q4_K_M)",
            license = "Llama 3.2",
            note = "Meta-এর অতি দ্রুত ১B মডেল (0.81 GB), প্রায় সব llama.cpp বিল্ডে সাপোর্টেড।",
            mainModel = ModelFileSpec(
                fileName = "Llama-3.2-1B-Instruct-Q4_K_M.gguf",
                downloadUrl = "https://huggingface.co/bartowski/Llama-3.2-1B-Instruct-GGUF/resolve/main/Llama-3.2-1B-Instruct-Q4_K_M.gguf",
                expectedSha256 = "6f85a640a97cf2bf5b8e764087b1e83da0fdb51d7c9fab7d0fece9385611df83",
                approxBytes = 807_694_464L
            ),
            mmproj = null
        ),

        // Hybrid alternatives
        ModePackageSpec(
            mode = AssistantMode.HYBRID,
            displayName = "SmolVLM2-2.2B-Instruct (Q4_K_M) + mmproj-Q8_0",
            license = "Apache-2.0",
            note = "খুব কম RAM-এ চলে এমন ভিশন মডেল (মোট 1.71 GB)।",
            mainModel = ModelFileSpec(
                fileName = "SmolVLM2-2.2B-Instruct-Q4_K_M.gguf",
                downloadUrl = "https://huggingface.co/ggml-org/SmolVLM2-2.2B-Instruct-GGUF/resolve/main/SmolVLM2-2.2B-Instruct-Q4_K_M.gguf",
                expectedSha256 = "0cf76814555b8665149075b74ab6b5c1d428ea1d3d01c1918c12012e8d7c9f58",
                approxBytes = 1_112_602_656L
            ),
            mmproj = ModelFileSpec(
                fileName = "mmproj-SmolVLM2-2.2B-Instruct-Q8_0.gguf",
                downloadUrl = "https://huggingface.co/ggml-org/SmolVLM2-2.2B-Instruct-GGUF/resolve/main/mmproj-SmolVLM2-2.2B-Instruct-Q8_0.gguf",
                expectedSha256 = "ae07ea1facd07dd3230c4483b63e8cda96c6944ad2481f33d531f79e892dd024",
                approxBytes = 592_523_200L
            )
        ),
        ModePackageSpec(
            mode = AssistantMode.HYBRID,
            displayName = "Llama 3.2 3B-Instruct (Q4_K_M, Text-only)",
            license = "Llama 3.2",
            note = "Accessibility-only হলে দারুণ দ্রুত 3B অপশন (2.02 GB, mmproj লাগে না)।",
            mainModel = ModelFileSpec(
                fileName = "Llama-3.2-3B-Instruct-Q4_K_M.gguf",
                downloadUrl = "https://huggingface.co/bartowski/Llama-3.2-3B-Instruct-GGUF/resolve/main/Llama-3.2-3B-Instruct-Q4_K_M.gguf",
                expectedSha256 = "6c1a2b41161032677be168d354123594c0e6e67d2b9227c84f296ad037c728ff",
                approxBytes = 2_019_377_696L
            ),
            mmproj = null
        ),
        ModePackageSpec(
            mode = AssistantMode.HYBRID,
            displayName = "Phi-4-mini-instruct (Q4_K_M, Text-only)",
            license = "MIT",
            note = "Microsoft-এর 3.8B লজিক-চ্যাম্পিয়ন মডেল (2.49 GB, শুধু টেক্সট)।",
            mainModel = ModelFileSpec(
                fileName = "microsoft_Phi-4-mini-instruct-Q4_K_M.gguf",
                downloadUrl = "https://huggingface.co/bartowski/microsoft_Phi-4-mini-instruct-GGUF/resolve/main/microsoft_Phi-4-mini-instruct-Q4_K_M.gguf",
                expectedSha256 = "01999f17c39cc3074afae5e9c539bc82d45f2dd7faa3917c66cbef76fce8c0c2",
                approxBytes = 2_491_874_688L
            ),
            mmproj = null
        ),
        ModePackageSpec(
            mode = AssistantMode.HYBRID,
            displayName = "Qwen2.5-VL-3B-Instruct (Q3_K_M) + mmproj-F16",
            license = "Apache-2.0",
            note = "তোমার মূল প্ল্যানের Q3_K_M ভিশন অপশন (মোট 2.93 GB)।",
            mainModel = ModelFileSpec(
                fileName = "Qwen2.5-VL-3B-Instruct-Q3_K_M.gguf",
                downloadUrl = "https://huggingface.co/unsloth/Qwen2.5-VL-3B-Instruct-GGUF/resolve/main/Qwen2.5-VL-3B-Instruct-Q3_K_M.gguf",
                expectedSha256 = "d81878123537e2591705ec5c70da9e1a213efb597ab3a2594d2c7986710fd88c",
                approxBytes = 1_590_474_080L
            ),
            mmproj = ModelFileSpec(
                fileName = "mmproj-Qwen2.5-VL-3B-F16.gguf",
                downloadUrl = "https://huggingface.co/unsloth/Qwen2.5-VL-3B-Instruct-GGUF/resolve/main/mmproj-F16.gguf",
                expectedSha256 = "4c1240f514de94c81b70709b0f9a80c7e3297598ea7c83f39dc00b18ee5be60c",
                approxBytes = 1_338_428_256L
            )
        ),

        // Vision alternatives (8–12 GB+ RAM)
        ModePackageSpec(
            mode = AssistantMode.VISION,
            displayName = "Qwen3-VL-4B-Instruct (Q4_K_M) + mmproj-F16",
            license = "Apache-2.0",
            note = "৮–১২ GB RAM ফোনে UI কোঅর্ডিনেট ও OCR-এ Qwen2.5-VL-এর চেয়ে শক্তিশালী (মোট 3.33 GB)।",
            mainModel = ModelFileSpec(
                fileName = "Qwen3-VL-4B-Instruct-Q4_K_M.gguf",
                downloadUrl = "https://huggingface.co/unsloth/Qwen3-VL-4B-Instruct-GGUF/resolve/main/Qwen3-VL-4B-Instruct-Q4_K_M.gguf",
                expectedSha256 = "d4dcd426bfba75752a312b266b80fec8136fbaca13c62d93b7ac41fa67f0492b",
                approxBytes = 2_497_282_336L
            ),
            mmproj = ModelFileSpec(
                fileName = "mmproj-Qwen3-VL-4B-F16.gguf",
                downloadUrl = "https://huggingface.co/unsloth/Qwen3-VL-4B-Instruct-GGUF/resolve/main/mmproj-F16.gguf",
                expectedSha256 = "1b9f4e92f0fbda14d7d7b58baed86039b8a980fe503d9d6a9393f25c0028f1fc",
                approxBytes = 836_180_640L
            )
        ),
        ModePackageSpec(
            mode = AssistantMode.VISION,
            displayName = "Qwen3.5-4B (Q4_K_M) + mmproj-F16",
            license = "Apache-2.0",
            note = "২০২৬-এর টপ ছোট এজেন্ট মডেল — টুল কলিং + ভিশন দুটোই দারুণ (মোট 3.41 GB)।",
            mainModel = ModelFileSpec(
                fileName = "Qwen3.5-4B-Q4_K_M.gguf",
                downloadUrl = "https://huggingface.co/unsloth/Qwen3.5-4B-GGUF/resolve/main/Qwen3.5-4B-Q4_K_M.gguf",
                expectedSha256 = "00fe7986ff5f6b463e62455821146049db6f9313603938a70800d1fb69ef11a4",
                approxBytes = 2_740_937_888L
            ),
            mmproj = ModelFileSpec(
                fileName = "mmproj-Qwen3.5-4B-F16.gguf",
                downloadUrl = "https://huggingface.co/unsloth/Qwen3.5-4B-GGUF/resolve/main/mmproj-F16.gguf",
                expectedSha256 = "cd88edcf8d031894960bb0c9c5b9b7e1fea6ebee02b9f7ce925a00d12891f864",
                approxBytes = 672_423_616L
            )
        ),
        ModePackageSpec(
            mode = AssistantMode.VISION,
            displayName = "Gemma 3 4B-IT (Q4_K_M) + mmproj-F16",
            license = "Gemma",
            note = "Google-এর চমৎকার বাংলা ও বহুভাষিক ভিশন মডেল (মোট 3.34 GB)।",
            mainModel = ModelFileSpec(
                fileName = "gemma-3-4b-it-Q4_K_M.gguf",
                downloadUrl = "https://huggingface.co/ggml-org/gemma-3-4b-it-GGUF/resolve/main/gemma-3-4b-it-Q4_K_M.gguf",
                expectedSha256 = "882e8d2db44dc554fb0ea5077cb7e4bc49e7342a1f0da57901c0802ea21a0863",
                approxBytes = 2_489_757_856L
            ),
            mmproj = ModelFileSpec(
                fileName = "mmproj-gemma-3-4b-f16.gguf",
                downloadUrl = "https://huggingface.co/ggml-org/gemma-3-4b-it-GGUF/resolve/main/mmproj-model-f16.gguf",
                expectedSha256 = "8c0fb064b019a6972856aaae2c7e4792858af3ca4561be2dbf649123ba6c40cb",
                approxBytes = 851_251_104L
            )
        ),
        ModePackageSpec(
            mode = AssistantMode.VISION,
            displayName = "Gemma 4 E2B-IT (Q4_K_M) + mmproj-F16",
            license = "Apache-2.0",
            note = "২০২৬-এর Gemma 4 Apache-2.0 মাল্টিমোডাল (মোট 4.09 GB — শুধু 12 GB+ RAM)।",
            mainModel = ModelFileSpec(
                fileName = "gemma-4-E2B-it-Q4_K_M.gguf",
                downloadUrl = "https://huggingface.co/unsloth/gemma-4-E2B-it-GGUF/resolve/main/gemma-4-E2B-it-Q4_K_M.gguf",
                expectedSha256 = "740185b21d22ceb83a11c3aa62ad5842ef32c70f6096d756bbee85a1e4ec34b8",
                approxBytes = 3_106_738_272L
            ),
            mmproj = ModelFileSpec(
                fileName = "mmproj-gemma-4-E2B-f16.gguf",
                downloadUrl = "https://huggingface.co/unsloth/gemma-4-E2B-it-GGUF/resolve/main/mmproj-F16.gguf",
                expectedSha256 = "140be8d7849741f88c50757d529b84373ee8e27052cc2236855b537f4a8215fa",
                approxBytes = 985_654_080L
            )
        )
    )
}
