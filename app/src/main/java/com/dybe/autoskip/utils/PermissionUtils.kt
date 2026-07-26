package com.dybe.autoskip.utils

import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.text.TextUtils
import com.dybe.autoskip.services.AutoSkipService

fun isAccessibilityEnabled(context: Context): Boolean {
    val accessibilityEnabled = try {
        Settings.Secure.getInt(
            context.contentResolver,
            Settings.Secure.ACCESSIBILITY_ENABLED
        )
    } catch (e: Settings.SettingNotFoundException) {
        0
    }
    if (accessibilityEnabled != 1) return false

    val enabledServicesSetting = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
    ) ?: return false

    val expectedComponentName = ComponentName(context, AutoSkipService::class.java)
    val expectedFlattened = expectedComponentName.flattenToString()
    val expectedShortFlattened = expectedComponentName.flattenToShortString()

    val colonSplitter = TextUtils.SimpleStringSplitter(':')
    colonSplitter.setString(enabledServicesSetting)

    while (colonSplitter.hasNext()) {
        val componentNameString = colonSplitter.next()
        if (componentNameString.equals(expectedFlattened, ignoreCase = true) ||
            componentNameString.equals(expectedShortFlattened, ignoreCase = true)) {
            return true
        }
        val enabledComponent = ComponentName.unflattenFromString(componentNameString)
        if (enabledComponent != null && enabledComponent == expectedComponentName) {
            return true
        }
    }

    return false
}