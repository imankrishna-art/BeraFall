package dev.ankanbera.berafall.engine.agent

import dev.ankanbera.berafall.core.config.AppConstants
import dev.ankanbera.berafall.core.model.AgentAction
import dev.ankanbera.berafall.core.model.ConfirmRequest
import dev.ankanbera.berafall.core.model.HandoverReason
import dev.ankanbera.berafall.core.model.ScreenSnapshot
import dev.ankanbera.berafall.core.model.UserSettings
import dev.ankanbera.berafall.core.safety.SafetyGuard
import dev.ankanbera.berafall.engine.llm.LocalLlmEngine
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive

sealed interface AgentEvent {
    data class Status(val text: String) : AgentEvent
    data class NeedsConfirm(val request: ConfirmRequest) : AgentEvent
    data class Handover(val reason: HandoverReason, val message: String) : AgentEvent
    data class Finished(val message: String) : AgentEvent
}

/**
 * Event-driven agent loop:
 * Observe screen -> SafetyGuard hard check -> Local LLM JSON action -> Confirm gate -> Execute.
 * Stops immediately on cancel or sensitive screen handover.
 */
class AgentOrchestrator(
    private val llmEngine: LocalLlmEngine,
    private val actionExecutor: ActionExecutor,
    private val observeScreen: suspend (needScreenshot: Boolean) -> ScreenSnapshot?,
    private val awaitUserConfirm: suspend (ConfirmRequest) -> Boolean,
    private val onEvent: (AgentEvent) -> Unit
) {
    @Volatile
    private var cancelled: Boolean = false
    private var pendingConfirm: CompletableDeferred<Boolean>? = null

    private val json = Json { ignoreUnknownKeys = true }

    fun stopImmediately() {
        cancelled = true
        pendingConfirm?.complete(false)
        llmEngine.cancel()
        actionExecutor.cancelActiveGesture()
        onEvent(AgentEvent.Finished("থামানো হয়েছে"))
    }

    fun resolveConfirm(approved: Boolean) {
        pendingConfirm?.complete(approved)
    }

    suspend fun runGoal(
        userCommand: String,
        settings: UserSettings,
        maxSteps: Int = 8
    ) {
        cancelled = false
        onEvent(AgentEvent.Status("বুঝছি: $userCommand"))

        if (!llmEngine.isLoaded) {
            // Fast built-in heuristic for simple direct commands even before a GGUF model is loaded.
            if (tryDirectOpenCommand(userCommand)) return
            onEvent(
                AgentEvent.Handover(
                    HandoverReason.MODEL_NOT_READY,
                    "${settings.selectedMode.title} মডেল এখনো লোড হয়নি — Model Manager থেকে সেট করুন"
                )
            )
            return
        }

        val needsVision = settings.selectedMode.usesScreenshots
        for (step in 1..maxSteps) {
            if (cancelled) return
            val snapshot = observeScreen(needsVision) ?: run {
                onEvent(AgentEvent.Handover(HandoverReason.SECURE_SCREEN, AppConstants.USER_HANDOVER_MESSAGE))
                return
            }

            val safetyBlock = SafetyGuard.evaluateScreen(snapshot, settings.customBlockedPackages)
            if (safetyBlock != null) {
                onEvent(AgentEvent.Handover(safetyBlock, AppConstants.USER_HANDOVER_MESSAGE))
                return
            }

            val prompt = buildPrompt(userCommand, snapshot, settings.languageTag)
            val rawResult = llmEngine.generateActionJson(
                prompt = prompt,
                screenshotJpeg = if (needsVision) snapshot.screenshotJpeg else null,
                gbnfGrammar = GbnfActionGrammar.actionJson
            )
            val rawJson = rawResult.getOrElse { err ->
                onEvent(AgentEvent.Finished(err.message ?: "LLM error"))
                return
            }

            val action = parseAction(rawJson) ?: run {
                onEvent(AgentEvent.Finished("অ্যাকশন বোঝা যায়নি"))
                return
            }

            if (action is AgentAction.Handover) {
                onEvent(AgentEvent.Handover(HandoverReason.OTP_OR_PIN_DETECTED, AppConstants.USER_HANDOVER_MESSAGE))
                return
            }
            if (action is AgentAction.Done) {
                onEvent(AgentEvent.Finished(action.message))
                return
            }

            val targetElement = when (action) {
                is AgentAction.Tap -> action.elementIndex?.let { idx -> snapshot.elements.firstOrNull { it.index == idx } }
                is AgentAction.TypeText -> action.elementIndex?.let { idx -> snapshot.elements.firstOrNull { it.index == idx } }
                else -> null
            }
            if (targetElement != null && SafetyGuard.isElementBlocked(targetElement)) {
                onEvent(AgentEvent.Handover(HandoverReason.PASSWORD_FIELD, AppConstants.USER_HANDOVER_MESSAGE))
                return
            }

            if (SafetyGuard.requiresConfirmation(action, targetElement)) {
                val request = ConfirmRequest(
                    summary = (action as? AgentAction.Confirm)?.summary ?: "এই কাজটি নিশ্চিত করবেন?",
                    kind = (action as? AgentAction.Confirm)?.kind ?: "sensitive_action",
                    pendingAction = action
                )
                onEvent(AgentEvent.NeedsConfirm(request))
                val approved = awaitUserConfirm(request)
                if (!approved || cancelled) {
                    onEvent(AgentEvent.Finished("বাতিল করা হয়েছে"))
                    return
                }
            }

            val outcome = actionExecutor.execute(action, snapshot)
            outcome.onSuccess { onEvent(AgentEvent.Status(it)) }
                .onFailure {
                    onEvent(AgentEvent.Finished(it.message ?: "Action failed"))
                    return
                }

            if (action is AgentAction.Highlight) {
                onEvent(AgentEvent.Finished(action.label.ifBlank { "দেখিয়ে দিলাম!" }))
                return
            }
            // Wait briefly for the UI tree to settle before the next event-driven observation.
            delay(550L)
        }
        onEvent(AgentEvent.Finished("ধাপ শেষ — আবার বলুন যদি আরও কিছু লাগে"))
    }

    private suspend fun tryDirectOpenCommand(command: String): Boolean {
        val lower = command.lowercase()
        val appMap = listOf(
            listOf("whatsapp", "হোয়াটসঅ্যাপ", "হোয়াটসঅ্যাপ") to ("com.whatsapp" to "WhatsApp"),
            listOf("chrome", "ক্রোম") to ("com.android.chrome" to "Chrome"),
            listOf("youtube", "ইউটিউব") to ("com.google.android.youtube" to "YouTube"),
            listOf("settings", "সেটিংস") to ("com.android.settings" to "Settings"),
            listOf("snapseed", "স্ন্যাপসিড") to ("com.niksoftware.snapseed" to "Snapseed"),
            listOf("capcut", "ক্যাপকাট") to ("com.lemon.lvoverseas" to "CapCut")
        )
        val match = appMap.firstOrNull { (keys, _) -> keys.any { lower.contains(it) } } ?: return false
        val wantsOpen = listOf("open", "খোলো", "খুল", "চালু").any { lower.contains(it) }
        if (!wantsOpen) return false
        val (pkg, label) = match.second
        onEvent(AgentEvent.Status("$label খুলছি..."))
        val dummySnapshot = ScreenSnapshot(packageName = "", elements = emptyList())
        val res = actionExecutor.execute(AgentAction.OpenApp(pkg, label), dummySnapshot)
        onEvent(AgentEvent.Finished(res.getOrElse { it.message ?: "$label খোলা যায়নি" }))
        return true
    }

    private fun buildPrompt(command: String, snapshot: ScreenSnapshot, lang: String): String {
        val elementsText = snapshot.elements.joinToString("\n") { el ->
            val flags = buildString {
                if (el.clickable) append(" clickable")
                if (el.editable) append(" editable")
                if (el.isPassword) append(" PASSWORD_BLOCKED")
            }
            val label = if (el.isPassword) "[BLOCKED]" else (el.text.ifBlank { el.contentDescription })
            "#${el.index} (${el.className.substringAfterLast('.')}): \"$label\"$flags [${el.bounds.left},${el.bounds.top},${el.bounds.right},${el.bounds.bottom}]"
        }
        return """
            You are BeraFall, an on-device Android assistant (lang=$lang).
            Never read passwords, OTP, UPI PIN, or CAPTCHA: return {"action":"handover","reason":"sensitive"}.
            If the user asks "where is" / "দেখিয়ে দাও", return {"action":"highlight","element_index":N,"label":"..."}.
            Otherwise output ONE JSON action: open_app, tap, type_text, scroll, confirm, handover, or done.
            User command: $command
            Current app: ${snapshot.packageName}
            UI elements:
            $elementsText
        """.trimIndent()
    }

    private fun parseAction(raw: String): AgentAction? = runCatching {
        val obj = json.parseToJsonElement(raw) as? JsonObject ?: return null
        when (obj["action"]?.jsonPrimitive?.content) {
            "open_app" -> AgentAction.OpenApp(
                packageName = obj["package_name"]?.jsonPrimitive?.content.orEmpty(),
                label = obj["label"]?.jsonPrimitive?.content ?: "App"
            )
            "tap" -> AgentAction.Tap(
                elementIndex = obj["element_index"]?.jsonPrimitive?.intOrNull,
                x = obj["x"]?.jsonPrimitive?.intOrNull,
                y = obj["y"]?.jsonPrimitive?.intOrNull
            )
            "type_text" -> AgentAction.TypeText(
                elementIndex = obj["element_index"]?.jsonPrimitive?.intOrNull,
                text = obj["text"]?.jsonPrimitive?.content.orEmpty(),
                submit = obj["submit"]?.jsonPrimitive?.booleanOrNull ?: false
            )
            "scroll" -> AgentAction.Scroll(
                direction = obj["direction"]?.jsonPrimitive?.content ?: "down"
            )
            "highlight" -> AgentAction.Highlight(
                elementIndex = obj["element_index"]?.jsonPrimitive?.intOrNull ?: 1,
                label = obj["label"]?.jsonPrimitive?.content ?: "এখানে দেখো!"
            )
            "confirm" -> AgentAction.Confirm(
                summary = obj["summary"]?.jsonPrimitive?.content ?: "নিশ্চিত করবেন?",
                kind = obj["kind"]?.jsonPrimitive?.content ?: "action"
            )
            "handover" -> AgentAction.Handover(
                reason = obj["reason"]?.jsonPrimitive?.content ?: "sensitive"
            )
            "done" -> AgentAction.Done(
                message = obj["message"]?.jsonPrimitive?.content ?: "কাজ সম্পন্ন!"
            )
            else -> null
        }
    }.getOrNull()
}
