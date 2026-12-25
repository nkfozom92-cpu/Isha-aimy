package com.example.memory

/**
 * Blocks credentials, secrets, OTPs, PINs, API keys, and payment details
 * from ever being stored inside long-term memory.
 */
object SensitiveDataGuard {

    private val sensitiveKeywords = listOf(
        "password", "passwd", "passcode", "pwd", "पासवर्ड",
        "otp", "one time password", "verification code", "ओटीपी",
        "pin", "mpin", "upi pin", "atm pin", "cvv", "cvc", "पिन",
        "api key", "apikey", "secret key", "access token", "private key",
        "credit card", "debit card", "card number", "expiry date", "bank account",
        "account number", "ifsc", "routing number", "ssn", "aadhaar", "aadhar",
        "pan number", "net banking", "seed phrase", "recovery phrase"
    )

    private val apiKeyPatterns = listOf(
        Regex("""AIza[0-9A-Za-z\-_]{20,}"""),
        Regex("""sk-[0-9A-Za-z\-_]{20,}"""),
        Regex("""ghp_[0-9A-Za-z]{20,}"""),
        Regex("""eyJ[0-9A-Za-z\-_]+\.[0-9A-Za-z\-_]+\.[0-9A-Za-z\-_]+""")
    )

    private val digitRunPattern = Regex("""\b(?:\d[ -]?){13,19}\b""")
    private val otpValuePattern = Regex("""\b(?:otp|pin|mpin|cvv|passcode)\s*(?:is|hai|:|=)?\s*\d{3,8}\b""", RegexOption.IGNORE_CASE)

    fun check(text: String): String? {
        val normalized = text.lowercase()
        if (apiKeyPatterns.any { it.containsMatchIn(text) }) {
            return "API keys or auth tokens cannot be saved to memory."
        }
        if (otpValuePattern.containsMatchIn(text)) {
            return "OTPs, PINs, and security codes cannot be saved to memory."
        }
        if (sensitiveKeywords.any { keyword ->
                // Check word boundaries for short ASCII tokens like "pin" or "otp"
                if (keyword.length <= 4 && keyword.all { it.isLetter() && it.code < 128 }) {
                    Regex("""\b${Regex.escape(keyword)}\b""", RegexOption.IGNORE_CASE).containsMatchIn(normalized)
                } else {
                    normalized.contains(keyword)
                }
            }
        ) {
            return "Passwords, OTPs, PINs, API keys, and payment details cannot be saved to memory."
        }
        if (digitRunPattern.containsMatchIn(text)) {
            return "Card or bank account numbers cannot be saved to memory."
        }
        return null
    }
}
