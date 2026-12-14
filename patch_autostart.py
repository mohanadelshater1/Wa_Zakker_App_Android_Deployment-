import re

with open('app/src/main/java/com/example/ui/viewmodel/SajdahViewModel.kt', 'r') as f:
    text = f.read()

autostart_func = """    fun getBatteryOptimizationIntent(): android.content.Intent {
        return android.content.Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = android.net.Uri.parse("package:${context.packageName}")
        }
    }

    fun getAutoStartIntents(): List<android.content.Intent> {
        val intents = mutableListOf<android.content.Intent>()
        val manufacturer = android.os.Build.MANUFACTURER.lowercase()
        try {
            when {
                "xiaomi".equals(manufacturer, ignoreCase = true) -> {
                    intents.add(android.content.Intent().apply {
                        component = android.content.ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity")
                    })
                }
                "oppo".equals(manufacturer, ignoreCase = true) -> {
                    intents.add(android.content.Intent().apply {
                        component = android.content.ComponentName("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity")
                    })
                }
                "vivo".equals(manufacturer, ignoreCase = true) -> {
                    intents.add(android.content.Intent().apply {
                        component = android.content.ComponentName("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity")
                    })
                }
                "oneplus".equals(manufacturer, ignoreCase = true) -> {
                    intents.add(android.content.Intent().apply {
                        component = android.content.ComponentName("com.oneplus.security", "com.oneplus.security.chainlaunch.view.AllowAutoStartActivity")
                    })
                }
                "samsung".equals(manufacturer, ignoreCase = true) -> {
                    intents.add(android.content.Intent().apply {
                        component = android.content.ComponentName("com.samsung.android.lool", "com.samsung.android.sm.ui.battery.BatteryActivity")
                    })
                }
            }
        } catch (e: Exception) {}
        intents.add(android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:${context.packageName}")))
        return intents
    }"""

text = re.sub(r'    fun getBatteryOptimizationIntent\(\): android\.content\.Intent \{\n        return android\.content\.Intent\(android\.provider\.Settings\.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS\)\.apply \{\n            data = android\.net\.Uri\.parse\("package:\$\{context\.packageName\}"\)\n        \}\n    \}', autostart_func, text)

with open('app/src/main/java/com/example/ui/viewmodel/SajdahViewModel.kt', 'w') as f:
    f.write(text)
