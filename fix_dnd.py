import re

def update_file(filepath):
    with open(filepath, 'r') as f:
        content = f.read()

    new_code = """
                val notifManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
                var pendingSilentType by remember { mutableStateOf("") }
                val dndIntentLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                    contract = androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
                ) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && notifManager.isNotificationPolicyAccessGranted) {
                        if (pendingSilentType.isNotEmpty()) {
                            viewModel.updateAutoSilentMode(pendingSilentType)
                            pendingSilentType = ""
                        }
                    } else {
                        android.widget.Toast.makeText(context, "لم يتم منح صلاحية عدم الإزعاج", android.widget.Toast.LENGTH_SHORT).show()
                        pendingSilentType = ""
                    }
                }

                val onSilentModeSelect: (String) -> Unit = { type ->
                    if ((type == "silent" || type == "vibrate") && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !notifManager.isNotificationPolicyAccessGranted) {
                        pendingSilentType = type
                        val intent = Intent(android.provider.Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                        dndIntentLauncher.launch(intent)
                        android.widget.Toast.makeText(context, "يرجى منح صلاحية عدم الإزعاج", android.widget.Toast.LENGTH_LONG).show()
                    } else {
                        viewModel.updateAutoSilentMode(type)
                    }
                }
"""
    
    # Use regex to replace the block
    content = re.sub(
        r'val notifManager = context\.getSystemService\(Context\.NOTIFICATION_SERVICE\).*?val onSilentModeSelect.*?\}',
        new_code.strip(),
        content,
        flags=re.DOTALL
    )
    
    with open(filepath, 'w') as f:
        f.write(content)

update_file('app/src/main/java/com/example/ui/screens/MainDashboard.kt')
