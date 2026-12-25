package com.example.device

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.ai.DeviceActionType
import com.example.ai.PlannedAction
import java.net.URLEncoder

sealed class ActionExecutionOutcome {
    data class Executed(val message: String) : ActionExecutionOutcome()
    data class ScreenRead(val untrustedText: String) : ActionExecutionOutcome()
    data class NeedsConfirmation(val action: PlannedAction, val summary: String) : ActionExecutionOutcome()
    data class Failed(val message: String) : ActionExecutionOutcome()
}

class ActionExecutor(
    private val context: Context,
    private val appLauncher: AppLauncher
) {
    private val sensitiveAppKeywords = listOf(
        "bank", "pay", "gpay", "phonepe", "paytm", "upi", "wallet", "crypto", "binance", "settings"
    )

    private val riskyTapKeywords = listOf(
        "send", "pay", "buy", "purchase", "delete", "remove", "transfer", "confirm",
        "logout", "sign out", "unsubscribe", "order", "submit", "পাঠান", "মুছুন", "भेजें"
    )

    fun evaluateAndExecute(action: PlannedAction, alreadyConfirmed: Boolean): ActionExecutionOutcome {
        return when (action.type) {
            DeviceActionType.NONE -> ActionExecutionOutcome.Executed("")

            DeviceActionType.OPEN_APP -> {
                val target = action.target.trim()
                val risky = action.requiresConfirmation ||
                    sensitiveAppKeywords.any { target.lowercase().contains(it) }
                if (risky && !alreadyConfirmed) {
                    ActionExecutionOutcome.NeedsConfirmation(
                        action,
                        action.reason.ifBlank { "Open \"$target\"?" }
                    )
                } else {
                    when (val result = appLauncher.launch(target)) {
                        is LaunchResult.Launched ->
                            ActionExecutionOutcome.Executed("Opened ${result.appName}.")
                        is LaunchResult.NotFound ->
                            ActionExecutionOutcome.Failed("Could not find an app named \"$target\".")
                    }
                }
            }

            DeviceActionType.READ_SCREEN -> {
                val snapshot = IshaAccessibilityService.getScreenSnapshot()
                if (snapshot.isNullOrBlank()) {
                    ActionExecutionOutcome.Failed(
                        "Screen Reader is disabled or no screen text is visible. Enable ISHA Screen Reader in Settings."
                    )
                } else {
                    ActionExecutionOutcome.ScreenRead(snapshot)
                }
            }

            DeviceActionType.GLOBAL_ACTION -> {
                val service = IshaAccessibilityService.getInstance()
                    ?: return ActionExecutionOutcome.Failed(
                        "Enable ISHA Screen Reader in Settings to control Back, Home, Recents, or Screenshots."
                    )
                val target = action.target.trim().uppercase()
                if (service.performSystemAction(target)) {
                    ActionExecutionOutcome.Executed("Done: ${target.lowercase().replace('_', ' ')}.")
                } else {
                    ActionExecutionOutcome.Failed("Could not perform \"$target\".")
                }
            }

            DeviceActionType.SCROLL -> {
                val service = IshaAccessibilityService.getInstance()
                    ?: return ActionExecutionOutcome.Failed(
                        "Enable ISHA Screen Reader in Settings to scroll the screen."
                    )
                val dir = if (action.target.equals("UP", ignoreCase = true)) "UP" else "DOWN"
                if (service.scrollScreen(dir)) {
                    ActionExecutionOutcome.Executed("Scrolled ${dir.lowercase()}.")
                } else {
                    ActionExecutionOutcome.Failed("No scrollable area found on the current screen.")
                }
            }

            DeviceActionType.TAP_TEXT -> {
                val target = action.target.trim()
                if (target.isEmpty()) return ActionExecutionOutcome.Failed("No button label specified to tap.")
                val risky = action.requiresConfirmation ||
                    riskyTapKeywords.any { target.lowercase().contains(it) }
                if (risky && !alreadyConfirmed) {
                    return ActionExecutionOutcome.NeedsConfirmation(
                        action,
                        action.reason.ifBlank { "Tap \"$target\" on screen?" }
                    )
                }
                val service = IshaAccessibilityService.getInstance()
                    ?: return ActionExecutionOutcome.Failed(
                        "Enable ISHA Screen Reader in Settings to tap items on screen."
                    )
                if (service.clickByText(target)) {
                    ActionExecutionOutcome.Executed("Tapped \"$target\".")
                } else {
                    ActionExecutionOutcome.Failed("Could not find \"$target\" on the current screen.")
                }
            }

            DeviceActionType.TYPE_TEXT -> {
                val text = action.target.ifBlank { action.message }
                if (text.isEmpty()) return ActionExecutionOutcome.Failed("No text specified to type.")
                val service = IshaAccessibilityService.getInstance()
                    ?: return ActionExecutionOutcome.Failed(
                        "Enable ISHA Screen Reader in Settings to type into apps."
                    )
                if (service.typeIntoFocusedField(text)) {
                    ActionExecutionOutcome.Executed("Typed text into the active box.")
                } else {
                    ActionExecutionOutcome.Failed("No editable text box found. Tap an input field first.")
                }
            }

            DeviceActionType.SEND_MESSAGE -> {
                val body = action.message.ifBlank { action.target }.trim()
                val recipient = action.recipient.trim()
                val channel = if (action.channel.equals("WHATSAPP", ignoreCase = true)) "WHATSAPP" else "SMS"
                if (body.isEmpty()) {
                    return ActionExecutionOutcome.Failed("Message text is empty.")
                }
                if (!alreadyConfirmed) {
                    val toLabel = if (recipient.isNotBlank()) " to $recipient" else ""
                    val summary = action.reason.ifBlank {
                        "Prepare $channel message$toLabel:\n\"$body\""
                    }
                    return ActionExecutionOutcome.NeedsConfirmation(action, summary)
                }
                launchMessageIntent(channel, recipient, body)
            }

            DeviceActionType.CALL_NUMBER -> {
                val number = action.recipient.ifBlank { action.target }.trim()
                if (number.isEmpty()) {
                    return ActionExecutionOutcome.Failed("No phone number specified.")
                }
                if (!alreadyConfirmed) {
                    return ActionExecutionOutcome.NeedsConfirmation(
                        action,
                        action.reason.ifBlank { "Open dialer to call $number?" }
                    )
                }
                val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(number)}")).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runCatching {
                    context.startActivity(dialIntent)
                    ActionExecutionOutcome.Executed("Opened dialer for $number.")
                }.getOrElse {
                    ActionExecutionOutcome.Failed("Could not open dialer.")
                }
            }

            DeviceActionType.SEARCH_WEB -> {
                val query = action.target.ifBlank { action.message }.trim()
                if (query.isEmpty()) return ActionExecutionOutcome.Failed("No search query provided.")
                val encoded = URLEncoder.encode(query, Charsets.UTF_8.name())
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=$encoded")).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runCatching {
                    context.startActivity(intent)
                    ActionExecutionOutcome.Executed("Searching Google for \"$query\".")
                }.getOrElse {
                    ActionExecutionOutcome.Failed("Could not open browser for search.")
                }
            }
        }
    }

    private fun launchMessageIntent(channel: String, recipient: String, body: String): ActionExecutionOutcome {
        return runCatching {
            if (channel == "WHATSAPP") {
                val digits = recipient.filter { it.isDigit() || it == '+' }.removePrefix("+")
                val intent = if (digits.length >= 7) {
                    val encoded = URLEncoder.encode(body, Charsets.UTF_8.name())
                    Intent(Intent.ACTION_VIEW, Uri.parse("https://api.whatsapp.com/send?phone=$digits&text=$encoded"))
                } else {
                    Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, body)
                        setPackage("com.whatsapp")
                    }
                }.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                context.startActivity(intent)
                ActionExecutionOutcome.Executed("Opened WhatsApp with your message ready.")
            } else {
                val uri = if (recipient.isNotBlank()) {
                    Uri.parse("smsto:${Uri.encode(recipient)}")
                } else {
                    Uri.parse("smsto:")
                }
                val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
                    putExtra("sms_body", body)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                ActionExecutionOutcome.Executed("Opened Messages with your draft ready.")
            }
        }.getOrElse {
            ActionExecutionOutcome.Failed("Could not open $channel messaging app.")
        }
    }
}
