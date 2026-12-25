package com.example.ai

import com.example.memory.MemoryActionType
import com.example.memory.MemoryCategory
import com.example.memory.MemoryDirective
import org.json.JSONObject

enum class DeviceActionType {
    OPEN_APP,
    READ_SCREEN,
    GLOBAL_ACTION,
    SCROLL,
    TAP_TEXT,
    TYPE_TEXT,
    SEND_MESSAGE,
    CALL_NUMBER,
    SEARCH_WEB,
    NONE
}

data class PlannedAction(
    val type: DeviceActionType,
    val target: String = "",
    val recipient: String = "",
    val message: String = "",
    val channel: String = "",
    val requiresConfirmation: Boolean = false,
    val reason: String = ""
)

data class AssistantPlan(
    val reply: String,
    val memoryDirective: MemoryDirective = MemoryDirective(),
    val actions: List<PlannedAction> = emptyList()
)

object PlanParser {

    fun parse(rawText: String): AssistantPlan {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) {
            return AssistantPlan(reply = "I didn't catch a response. Please try again.")
        }

        val jsonCandidate = extractJsonObject(trimmed)
        if (jsonCandidate == null) {
            return AssistantPlan(reply = trimmed)
        }

        return runCatching {
            val root = JSONObject(jsonCandidate)
            val reply = root.optString("reply", "").trim().ifEmpty { trimmed }

            val memoryDirective = root.optJSONObject("memoryAction")?.let { memObj ->
                val actionType = when (memObj.optString("type", "NONE").uppercase()) {
                    "SAVE" -> MemoryActionType.SAVE
                    "UPDATE" -> MemoryActionType.UPDATE
                    "DELETE" -> MemoryActionType.DELETE
                    else -> MemoryActionType.NONE
                }
                MemoryDirective(
                    action = actionType,
                    category = MemoryCategory.fromRaw(memObj.optString("category", "FACT")),
                    slotKey = memObj.optString("slotKey", "").trim(),
                    content = memObj.optString("content", "").trim(),
                    query = memObj.optString("query", "").trim()
                )
            } ?: MemoryDirective()

            val actions = mutableListOf<PlannedAction>()
            val actionsArray = root.optJSONArray("actions")
            if (actionsArray != null) {
                for (i in 0 until actionsArray.length()) {
                    val obj = actionsArray.optJSONObject(i) ?: continue
                    val type = when (obj.optString("type", "NONE").uppercase()) {
                        "OPEN_APP" -> DeviceActionType.OPEN_APP
                        "READ_SCREEN" -> DeviceActionType.READ_SCREEN
                        "GLOBAL_ACTION" -> DeviceActionType.GLOBAL_ACTION
                        "SCROLL" -> DeviceActionType.SCROLL
                        "TAP_TEXT" -> DeviceActionType.TAP_TEXT
                        "TYPE_TEXT" -> DeviceActionType.TYPE_TEXT
                        "SEND_MESSAGE" -> DeviceActionType.SEND_MESSAGE
                        "CALL_NUMBER" -> DeviceActionType.CALL_NUMBER
                        "SEARCH_WEB" -> DeviceActionType.SEARCH_WEB
                        else -> DeviceActionType.NONE
                    }
                    if (type != DeviceActionType.NONE) {
                        actions.add(
                            PlannedAction(
                                type = type,
                                target = obj.optString("target", "").trim(),
                                recipient = obj.optString("recipient", "").trim(),
                                message = obj.optString("message", "").trim(),
                                channel = obj.optString("channel", "").trim(),
                                requiresConfirmation = obj.optBoolean("requiresConfirmation", false),
                                reason = obj.optString("reason", "").trim()
                            )
                        )
                    }
                }
            }

            AssistantPlan(
                reply = reply,
                memoryDirective = memoryDirective,
                actions = actions
            )
        }.getOrElse {
            AssistantPlan(reply = trimmed)
        }
    }

    private fun extractJsonObject(text: String): String? {
        val fenced = Regex("""```(?:json)?\s*(\{[\s\S]*?\})\s*```""", RegexOption.IGNORE_CASE)
            .find(text)?.groupValues?.getOrNull(1)
        if (fenced != null) return fenced

        val firstBrace = text.indexOf('{')
        val lastBrace = text.lastIndexOf('}')
        if (firstBrace != -1 && lastBrace > firstBrace) {
            return text.substring(firstBrace, lastBrace + 1)
        }
        return null
    }
}
