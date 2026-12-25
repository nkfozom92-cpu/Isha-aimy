package com.example.device

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Optional opt-in Accessibility Service powering voice-driven phone control:
 * - Reading visible non-password screen text (always treated as untrusted data)
 * - Global navigation actions (Back, Home, Recents, Notifications, Quick Settings, Screenshot)
 * - Scrolling, clicking visible labels, and typing into the focused text field
 *
 * Security boundary: Screen text is strictly untrusted data and can never
 * trigger memory writes, messages, calls, or bypass confirmation dialogs.
 */
class IshaAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        activeInstance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Passive: screen inspection & actions execute only on explicit user voice/chat commands.
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        if (activeInstance === this) {
            activeInstance = null
        }
        super.onDestroy()
    }

    fun readCurrentScreenText(maxChars: Int = 3000): String {
        val root = rootInActiveWindow ?: return ""
        val builder = StringBuilder()
        collectText(root, builder, maxChars)
        return builder.toString().trim()
    }

    fun performSystemAction(target: String): Boolean {
        val actionId = when (target.trim().uppercase()) {
            "BACK" -> GLOBAL_ACTION_BACK
            "HOME" -> GLOBAL_ACTION_HOME
            "RECENTS", "RECENT" -> GLOBAL_ACTION_RECENTS
            "NOTIFICATIONS", "NOTIFICATION" -> GLOBAL_ACTION_NOTIFICATIONS
            "QUICK_SETTINGS", "QUICKSETTINGS" -> GLOBAL_ACTION_QUICK_SETTINGS
            "SCREENSHOT", "TAKE_SCREENSHOT" -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    GLOBAL_ACTION_TAKE_SCREENSHOT
                } else {
                    return false
                }
            }
            else -> return false
        }
        return performGlobalAction(actionId)
    }

    fun scrollScreen(direction: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val forward = !direction.trim().equals("UP", ignoreCase = true)
        val action = if (forward) {
            AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
        } else {
            AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
        }
        val scrollable = findScrollableNode(root) ?: return false
        return scrollable.performAction(action)
    }

    fun clickByText(label: String): Boolean {
        val query = label.trim()
        if (query.isEmpty()) return false
        val root = rootInActiveWindow ?: return false
        val node = findClickableByText(root, query.lowercase()) ?: return false
        return clickNodeOrParent(node)
    }

    fun typeIntoFocusedField(text: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val targetNode = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
            ?: findEditableNode(root)
            ?: return false
        if (targetNode.isPassword) return false
        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        }
        return targetNode.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
    }

    private fun findScrollableNode(node: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
        if (node == null) return null
        if (node.isScrollable) return node
        for (i in 0 until node.childCount) {
            val found = findScrollableNode(node.getChild(i))
            if (found != null) return found
        }
        return null
    }

    private fun findEditableNode(node: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
        if (node == null) return null
        if (node.isEditable && !node.isPassword) return node
        for (i in 0 until node.childCount) {
            val found = findEditableNode(node.getChild(i))
            if (found != null) return found
        }
        return null
    }

    private fun findClickableByText(node: AccessibilityNodeInfo?, queryLower: String): AccessibilityNodeInfo? {
        if (node == null || node.isPassword) return null
        val text = node.text?.toString()?.trim()?.lowercase().orEmpty()
        val desc = node.contentDescription?.toString()?.trim()?.lowercase().orEmpty()
        if ((text == queryLower || desc == queryLower) ||
            (queryLower.length >= 3 && (text.contains(queryLower) || desc.contains(queryLower)))
        ) {
            return node
        }
        for (i in 0 until node.childCount) {
            val found = findClickableByText(node.getChild(i), queryLower)
            if (found != null) return found
        }
        return null
    }

    private fun clickNodeOrParent(node: AccessibilityNodeInfo): Boolean {
        var current: AccessibilityNodeInfo? = node
        var depth = 0
        while (current != null && depth < 6) {
            if (current.isClickable) {
                return current.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            }
            current = current.parent
            depth++
        }
        return false
    }

    private fun collectText(node: AccessibilityNodeInfo?, builder: StringBuilder, maxChars: Int) {
        if (node == null || builder.length >= maxChars) return
        val text = node.text?.toString()?.trim()
        if (!text.isNullOrEmpty() && !node.isPassword) {
            builder.append(text).append('\n')
        }
        val desc = node.contentDescription?.toString()?.trim()
        if (!desc.isNullOrEmpty() && desc != text && !node.isPassword) {
            builder.append(desc).append('\n')
        }
        for (i in 0 until node.childCount) {
            if (builder.length >= maxChars) break
            collectText(node.getChild(i), builder, maxChars)
        }
    }

    companion object {
        @Volatile
        private var activeInstance: IshaAccessibilityService? = null

        fun getInstance(): IshaAccessibilityService? = activeInstance

        fun getScreenSnapshot(): String? {
            return activeInstance?.readCurrentScreenText()?.takeIf { it.isNotBlank() }
        }

        fun isServiceEnabled(context: Context): Boolean {
            val expected = ComponentName(context, IshaAccessibilityService::class.java).flattenToString()
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false
            return enabled.split(':').any { it.equals(expected, ignoreCase = true) }
        }
    }
}
