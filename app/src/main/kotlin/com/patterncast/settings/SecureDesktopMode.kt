package com.patterncast.settings

import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import com.patterncast.core.display.SecureSettings

class SecureDesktopMode(private val context: Context) : SecureSettings {
    override fun canWrite(): Boolean =
        context.checkSelfPermission(android.Manifest.permission.WRITE_SECURE_SETTINGS) ==
            PackageManager.PERMISSION_GRANTED

    override fun get(): Int =
        Settings.Global.getInt(context.contentResolver, KEY, 0)

    override fun put(value: Int): Boolean {
        val stored = if (value == 0) 0 else 1
        return try {
            Settings.Global.putInt(context.contentResolver, KEY, stored)
        } catch (_: SecurityException) {
            false
        }
    }

    companion object {
        const val KEY = "force_desktop_mode_on_external_displays"
    }
}
