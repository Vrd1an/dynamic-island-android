package com.dynamic.island.engine

import android.graphics.Rect
import android.view.View

/**
 * Exact Hitbox Intersection & Collision Engine
 * Ported from web simulator collision engine to native Android View coordinate system.
 */
class HitboxCollisionEngine {

    data class CollisionResult(
        val isClockCollided: Boolean,
        val isSignalCollided: Boolean,
        val isWifiCollided: Boolean,
        val isBatteryCollided: Boolean,
        val islandLeft: Float,
        val islandRight: Float
    )

    private val islandRect = Rect()
    private val clockRect = Rect()
    private val signalRect = Rect()
    private val wifiRect = Rect()
    private val batteryRect = Rect()

    /**
     * Check collisions by measuring actual screen bounds of views
     * cushionDp: small margin cushion for aesthetic Apple-like proximity fade
     */
    fun evaluateCollision(
        islandView: View,
        clockView: View?,
        signalView: View?,
        wifiView: View?,
        batteryView: View?,
        cushionPx: Int = 8,
        isSplitActive: Boolean = false,
        splitBubbleWidthPx: Int = 0
    ): CollisionResult {
        islandView.getGlobalVisibleRect(islandRect)

        val islandLeft = islandRect.left.toFloat()
        var islandRight = islandRect.right.toFloat()

        if (isSplitActive && splitBubbleWidthPx > 0) {
            islandRight += splitBubbleWidthPx
        }

        var clockCollided = false
        var signalCollided = false
        var wifiCollided = false
        var batteryCollided = false

        clockView?.let {
            it.getGlobalVisibleRect(clockRect)
            if (clockRect.right > 0 && islandLeft <= (clockRect.right + cushionPx)) {
                clockCollided = true
            }
        }

        signalView?.let {
            it.getGlobalVisibleRect(signalRect)
            if (signalRect.left > 0 && islandRight >= (signalRect.left - cushionPx)) {
                signalCollided = true
            }
        }

        wifiView?.let {
            it.getGlobalVisibleRect(wifiRect)
            if (wifiRect.left > 0 && islandRight >= (wifiRect.left - cushionPx)) {
                wifiCollided = true
            }
        }

        batteryView?.let {
            it.getGlobalVisibleRect(batteryRect)
            if (batteryRect.left > 0 && islandRight >= (batteryRect.left - cushionPx)) {
                batteryCollided = true
            }
        }

        return CollisionResult(
            isClockCollided = clockCollided,
            isSignalCollided = signalCollided,
            isWifiCollided = wifiCollided,
            isBatteryCollided = batteryCollided,
            islandLeft = islandLeft,
            islandRight = islandRight
        )
    }

    /**
     * Apply smooth fade and scale transformation based on collision state
     */
    fun applyCollisionAnimations(
        view: View?,
        isCollided: Boolean,
        animateDurationMs: Long = 200L
    ) {
        if (view == null) return

        val targetAlpha = if (isCollided) 0f else 1f
        val targetScale = if (isCollided) 0.7f else 1f
        val targetTranslationX = if (isCollided) -10f else 0f

        view.animate()
            .alpha(targetAlpha)
            .scaleX(targetScale)
            .scaleY(targetScale)
            .setDuration(animateDurationMs)
            .start()
    }
}
