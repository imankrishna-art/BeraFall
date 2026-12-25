package dev.ankanbera.berafall.core.model

enum class AssistantMode(
    val title: String,
    val subtitle: String,
    val modelDisplayName: String,
    val sizeLabel: String,
    val recommendedRamGb: Int,
    val requiresMmproj: Boolean,
    val usesScreenshots: Boolean
) {
    /** Default mode tailored for 4–6 GB RAM phones: fast, accessibility-only, no mmproj. */
    LITE(
        title = "BeraFall Lite",
        subtitle = "Accessibility-only • দ্রুত ও হালকা (6 GB ফোনের জন্য Default)",
        modelDisplayName = "Qwen2.5-1.5B-Instruct (Q3_K_M / Q4_K_M)",
        sizeLabel = "0.8–1.0 GB",
        recommendedRamGb = 4,
        requiresMmproj = false,
        usesScreenshots = false
    ),

    /** Balanced mode: Qwen3.5-2B multimodal (1.95 GB total w/ mmproj), accessibility first + on-demand screenshot. */
    HYBRID(
        title = "BeraFall Hybrid",
        subtitle = "Accessibility + দরকার হলে Screenshot",
        modelDisplayName = "Qwen3.5-2B Q4_K_M + mmproj-F16",
        sizeLabel = "1.95 GB",
        recommendedRamGb = 6,
        requiresMmproj = true,
        usesScreenshots = true
    ),

    /** Full vision mode: official ggml-org Qwen2.5-VL-3B Q4_K_M + Q8_0 mmproj (2.77 GB total). */
    VISION(
        title = "BeraFall Vision",
        subtitle = "Event-driven Vision + Accessibility (8 GB+ RAM)",
        modelDisplayName = "Qwen2.5-VL-3B Q4_K_M + mmproj-Q8_0",
        sizeLabel = "2.77 GB",
        recommendedRamGb = 8,
        requiresMmproj = true,
        usesScreenshots = true
    )
}
