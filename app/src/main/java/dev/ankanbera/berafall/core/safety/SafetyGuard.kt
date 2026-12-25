package dev.ankanbera.berafall.core.safety

import dev.ankanbera.berafall.core.model.AgentAction
import dev.ankanbera.berafall.core.model.HandoverReason
import dev.ankanbera.berafall.core.model.ScreenElement
import dev.ankanbera.berafall.core.model.ScreenSnapshot

/**
 * Hard-coded safety rules enforced in code (NOT solely via LLM prompts).
 * Ensures BeraFall never reads/types passwords, never automates UPI/banking/password managers,
 * and always stops for CAPTCHA, OTP, or PIN screens.
 */
object SafetyGuard {

    val defaultBlockedPackages: Set<String> = setOf(
        // UPI / Payments (India)
        "com.google.android.apps.nbu.paisa.user", // Google Pay
        "com.phonepe.app",                        // PhonePe
        "net.one97.paytm",                        // Paytm
        "in.org.npci.upiapp",                     // BHIM
        "com.amazon.mShop.android.shopping",      // Amazon (includes Pay)
        "in.amazon.mShop.android.shopping",
        "com.mobikwik_new",                       // MobiKwik
        "com.dreamplug.androidapp",               // CRED
        // Common banking apps
        "com.sbi.lotusintouch",                   // YONO SBI
        "com.csam.icici.bank.imobile",            // iMobile Pay
        "com.snapwork.hdfc",                      // HDFC MobileBanking
        "com.axis.mobile",                        // Axis Mobile
        // Password managers
        "com.x8bit.bitwarden",                    // Bitwarden
        "keepass2android.keepass2android",        // KeePass2Android
        "com.lastpass.lpandroid",                 // LastPass
        "com.agilebits.onepassword"               // 1Password
    )

    private val captchaPatterns = listOf(
        Regex("captcha", RegexOption.IGNORE_CASE),
        Regex("verify you are human", RegexOption.IGNORE_CASE),
        Regex("i'?m not a robot", RegexOption.IGNORE_CASE),
        Regex("recaptcha|hcaptcha|turnstile", RegexOption.IGNORE_CASE)
    )

    private val pinOtpPatterns = listOf(
        Regex("upi\\s*pin", RegexOption.IGNORE_CASE),
        Regex("enter\\s*(your\\s*)?(pin|otp|mpin|cvv|passcode)", RegexOption.IGNORE_CASE),
        Regex("one[- ]time\\s*password", RegexOption.IGNORE_CASE),
        Regex("\\botp\\b", RegexOption.IGNORE_CASE)
    )

    private val confirmActionKeywords = listOf(
        "send", "পাঠাও", "delete", "মুছে", "call", "কল", "order", "অর্ডার", "pay", "পেমেন্ট"
    )

    fun evaluateScreen(
        snapshot: ScreenSnapshot,
        extraBlockedPackages: Set<String> = emptySet()
    ): HandoverReason? {
        if (snapshot.packageName in defaultBlockedPackages || snapshot.packageName in extraBlockedPackages) {
            return HandoverReason.BLOCKED_FINANCIAL_APP
        }

        val combinedText = snapshot.elements.joinToString(" ") {
            if (it.isPassword) "" else "${it.text} ${it.contentDescription}"
        }

        if (captchaPatterns.any { it.containsMatchIn(combinedText) }) {
            return HandoverReason.CAPTCHA_DETECTED
        }
        if (pinOtpPatterns.any { it.containsMatchIn(combinedText) }) {
            return HandoverReason.OTP_OR_PIN_DETECTED
        }
        return null
    }

    fun isElementBlocked(element: ScreenElement): Boolean = element.isPassword

    fun requiresConfirmation(action: AgentAction, targetElement: ScreenElement?): Boolean {
        if (action is AgentAction.Confirm) return true
        val label = buildString {
            targetElement?.let {
                append(it.text).append(' ').append(it.contentDescription)
            }
            if (action is AgentAction.TypeText && action.submit) {
                append(" send submit")
            }
        }.lowercase()
        return confirmActionKeywords.any { label.contains(it) }
    }
}
