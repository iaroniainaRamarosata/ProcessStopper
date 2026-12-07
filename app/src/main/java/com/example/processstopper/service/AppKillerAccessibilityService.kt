package com.example.processstopper.service

import android.accessibilityservice.AccessibilityService
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import java.util.concurrent.ConcurrentLinkedQueue

class AppKillerAccessibilityService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private var awaitingConfirmDialog = false

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (pendingPackages.isEmpty()) return
        val root = rootInActiveWindow ?: return

        if (!awaitingConfirmDialog) {
            val forceStopNode = findClickableNodeByTextOrId(
                root = root,
                texts = listOf("Force stop", "FORCE STOP", "Forcer l'arrêt"),
                viewIds = listOf("com.android.settings:id/right_button", "com.android.settings:id/force_stop_button")
            )
            if (forceStopNode != null && forceStopNode.isEnabled) {
                forceStopNode.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                awaitingConfirmDialog = true
                return
            }
        } else {
            val confirmNode = findClickableNodeByTextOrId(
                root = root,
                texts = listOf("OK", "Force stop", "FORCE STOP", "Forcer l'arrêt"),
                viewIds = listOf("android:id/button1")
            )
            if (confirmNode != null && confirmNode.isEnabled) {
                confirmNode.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                finishCurrentPackage()
            }
        }
    }

    private fun finishCurrentPackage() {
        awaitingConfirmDialog = false
        pendingPackages.poll()
        handler.postDelayed({
            performGlobalAction(GLOBAL_ACTION_BACK)
        }, 250L)
    }

    private fun findClickableNodeByTextOrId(
        root: AccessibilityNodeInfo,
        texts: List<String>,
        viewIds: List<String>
    ): AccessibilityNodeInfo? {
        for (id in viewIds) {
            val nodes = root.findAccessibilityNodeInfosByViewId(id)
            val match = nodes?.firstOrNull { it.isEnabled }
            if (match != null) return findClickableParentOrSelf(match)
        }
        for (text in texts) {
            val nodes = root.findAccessibilityNodeInfosByText(text)
            val match = nodes?.firstOrNull {
                it.text?.toString()?.equals(text, ignoreCase = true) == true
            }
            if (match != null) return findClickableParentOrSelf(match)
        }
        return null
    }

    private fun findClickableParentOrSelf(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        var current: AccessibilityNodeInfo? = node
        while (current != null) {
            if (current.isClickable && current.isEnabled) return current
            current = current.parent
        }
        return null
    }

    override fun onInterrupt() {
        awaitingConfirmDialog = false
    }

    companion object {
        private val pendingPackages = ConcurrentLinkedQueue<String>()

        fun enqueuePackage(packageName: String) {
            if (!pendingPackages.contains(packageName)) {
                pendingPackages.add(packageName)
            }
        }

        fun clearQueue() {
            pendingPackages.clear()
        }
    }
}
