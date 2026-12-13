package com.aurova.music.island

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent

/**
 * Hosts the Dynamic Island window. An accessibility service may draw above every app and the status bar,
 * so the island needs no "display over other apps" permission and works over any screen.
 * It reads nothing from the screen: the service only provides the window.
 */
class IslandAccessService : AccessibilityService() {
    override fun onServiceConnected() {
        instance = this
        listener?.invoke()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    override fun onUnbind(intent: Intent?): Boolean {
        if (instance === this) instance = null
        listener?.invoke()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    companion object {
        @Volatile var instance: IslandAccessService? = null
        /** Called when the service connects or disconnects, so the island can show or hide itself. */
        @Volatile var listener: (() -> Unit)? = null
    }
}
