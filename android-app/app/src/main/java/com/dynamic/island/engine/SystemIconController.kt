package com.dynamic.island.engine

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import android.util.Log

/**
 * SystemIconController manages native Android status bar icons through the
 * official Android SystemUI icon_blacklist setting (via WRITE_SECURE_SETTINGS).
 *
 * This directly commands the Android OS SystemUI to hide/show the real native icons
 * with zero artificial overlays.
 */
object SystemIconController {

    private const val TAG = "SystemIconController"
    private const val SETTING_ICON_BLACKLIST = "icon_blacklist"

    // Comprehensive Android SystemUI Icon Slot Identifiers across all vendors (Samsung, Xiaomi, Oppo, Pixel, etc.)
    const val SLOT_WIFI = "wifi,wlan"
    const val SLOT_MOBILE = "mobile,phone,phone_signal,phone_evdo_signal,cellular,signal,sim,data_connection,network,sub_signal,telephony"
    const val SLOT_BATTERY = "battery,battery_bar"
    const val SLOT_CLOCK = "clock"
    const val SLOT_VOLUME = "volume"
    const val SLOT_BLUETOOTH = "bluetooth"

    // Track original blacklist state before expansion
    private var initialBlacklist: String? = null
    private var isBlacklistActive = false

    /**
     * Checks if the app has been granted the required WRITE_SECURE_SETTINGS permission
     * via ADB command or Shizuku.
     */
    fun hasPermission(context: Context): Boolean {
        return context.checkCallingOrSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) ==
                PackageManager.PERMISSION_GRANTED
    }

    /**
     * Dynamically hide native icons on the real Android status bar
     */
    fun hideNativeIcons(context: Context, slots: List<String>) {
        if (!hasPermission(context)) {
            Log.w(TAG, "WRITE_SECURE_SETTINGS permission not granted. Cannot hide native icons.")
            return
        }

        try {
            if (!isBlacklistActive) {
                // Save whatever the user already had set
                initialBlacklist = Settings.Secure.getString(
                    context.contentResolver,
                    SETTING_ICON_BLACKLIST
                )
                isBlacklistActive = true
            }

            val currentSlots = initialBlacklist?.split(",")?.filter { it.isNotBlank() }?.toMutableSet()
                ?: mutableSetOf()

            slots.forEach { slotGroup ->
                slotGroup.split(",").forEach { s ->
                    currentSlots.add(s.trim())
                }
            }

            val blacklistString = currentSlots.joinToString(",")
            Settings.Secure.putString(
                context.contentResolver,
                SETTING_ICON_BLACKLIST,
                blacklistString
            )
            Log.d(TAG, "Native icons hidden successfully: $blacklistString")
        } catch (e: SecurityException) {
            Log.e(TAG, "Failed to write secure settings", e)
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected error hiding native icons", e)
        }
    }

    /**
     * Restore all native icons back to their original state
     */
    fun restoreNativeIcons(context: Context) {
        if (!hasPermission(context)) return

        try {
            if (isBlacklistActive) {
                Settings.Secure.putString(
                    context.contentResolver,
                    SETTING_ICON_BLACKLIST,
                    initialBlacklist
                )
                isBlacklistActive = false
                Log.d(TAG, "Native icons restored to original state.")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error restoring native icons", e)
        }
    }

    /**
     * Emergency reset: completely clear the icon blacklist
     */
    fun emergencyReset(context: Context): Boolean {
        return try {
            Settings.Secure.putString(
                context.contentResolver,
                SETTING_ICON_BLACKLIST,
                null
            )
            initialBlacklist = null
            isBlacklistActive = false
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed emergency reset", e)
            false
        }
    }
}
